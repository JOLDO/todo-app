package com.todo.ai.rag;

import lombok.RequiredArgsConstructor;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.CharArraySet;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.ko.KoreanPartOfSpeechStopFilter;
import org.apache.lucene.analysis.ko.KoreanTokenizer;
import org.apache.lucene.analysis.ko.POS;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.BoostQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 키워드 검색 (하이브리드의 한쪽). 벡터 검색이 약한 "정확한 단어"를 잡음: 고유명사(블루핸즈), 숫자, 짧은 단어
 *
 * Lucene + Nori(한국어 형태소 분석) + BM25(Lucene 기본 점수)
 * - Nori: "강남에서" → "강남"처럼 조사/어미를 품사로 떼고, "엔진오일" → "엔진오일, 엔진, 오일"로 복합어도 나눔
 * - BM25: 드문 단어일수록(IDF), 짧은 글에 나올수록(길이 정규화) 점수가 높음. 제목은 가중치 2배
 * - 색인은 요청마다 그 사용자의 할일로 메모리에 만들고 버림 → 할일 저장/수정/삭제 때 따로 동기화할 게 없음
 *   (할일은 사용자당 많아야 수백 개라 매번 만들어도 수 ms)
 *
 * MariaDB FULLTEXT를 쓰지 않는 이유: MySQL과 달리 ngram 파서가 없고, 기본 최소 토큰 길이(3)라 "치과" 같은
 * 두 글자 한국어 단어가 색인되지 않음
 */
@Component
@RequiredArgsConstructor
public class KeywordSearch {

    private static final int MAX_TOKENS = 6;
    private static final float TITLE_BOOST = 2f;
    private static final String ID = "id";
    private static final String TITLE = "title";
    private static final String CONTENT = "content";

    // 남길 품사: 일반명사, 고유명사, 영어, 숫자, 한자 (조사/어미/동사/대명사/의존명사("거", "번") 등은 전부 버림)
    private static final Set<POS.Tag> KEEP = EnumSet.of(POS.Tag.NNG, POS.Tag.NNP, POS.Tag.SL, POS.Tag.SN, POS.Tag.SH);  //NNG(일반명사), NNP(고유명사), SL(영어), SN(숫자), SH(한자)
    private static final Set<POS.Tag> DROP = EnumSet.complementOf(EnumSet.copyOf(KEEP));    //keep이 아닌것 //JKO(목적격 조사), VV(동사), NNB(의존명사), NP(대명사), EC(연결 어미)

    // 명사인데 검색에 의미 없는 말 (LLM이 "치과 관련 일정"처럼 보내는 경우가 많음). "알려줘", "있어" 같은 건 품사로 이미 빠짐
    private static final CharArraySet STOPWORDS = new CharArraySet(Set.of(  //불용어(이미 keep으로 사용할것을 분류했지만 명사에서도 사용안해도 될 명사가 있음)
            "일정", "관련", "할일", "약속", "계획", "이번", "다음", "지난"), true);

    // 색인과 검색어에 똑같이 적용: Nori로 쪼개기 → 명사/영어/숫자만 남기기 → 소문자 → 불용어 제거
    private static final Analyzer ANALYZER = new Analyzer() {
        @Override
        protected TokenStreamComponents createComponents(String fieldName) {
            Tokenizer tokenizer = new KoreanTokenizer(KoreanTokenizer.DEFAULT_TOKEN_ATTRIBUTE_FACTORY, null,
                    KoreanTokenizer.DecompoundMode.MIXED, false);   //기본설정, 사용자사전(없음), 복합어를 원래 단어와 쪼갠조각 둘다 보냄(비행기, 비행, 기), 사전에 없는 단어를 한 글자씩 따로 내보낼지(false = 안 함)
            TokenStream stream = new KoreanPartOfSpeechStopFilter(tokenizer, DROP); //토크나이저 쪼갠것중에 DROP에 해당하는 품사를 제외시킴
            stream = new LowerCaseFilter(stream);   //영어는 소문자로
            stream = new StopFilter(stream, STOPWORDS); //불용어 제거
            return new TokenStreamComponents(tokenizer, stream);    //토크나이저 쪼갠것에 stream설정 적용
        }
    };

    private final JdbcTemplate jdbcTemplate;    //DB에서 할일을 읽어오려고 사용

    /** BM25 점수 높은 순 할일 id (점수가 같으면 최근 것 먼저) */
    public List<Long> search(Long userId, String query, int topK) {
        List<String> tokens = tokenize(query);
        if (tokens.isEmpty()) {
            return List.of();
        }
        try (Directory directory = new ByteBuffersDirectory()) {    //lucene의 색인을 ram에 저장
            index(directory, userId);   //특정 유저의 할일들에 타이틀과 내용에 있는 토큰들과 등장횟수등을 정리해놓음
            try (DirectoryReader reader = DirectoryReader.open(directory)) {    //색인 읽는 용도
                IndexSearcher searcher = new IndexSearcher(reader); //색인검색
                List<Long> ids = new ArrayList<>();
                //searcher.search(toQuery(tokens), topK).scoreDocs : 색인검색을 하면 BM25점수를 매기고 높은 순으로 정렬된 scoreDocs가 만들어짐
                /*
                실제 저장 구조
                문서 0 → { id: 50 }
                문서 1 → { id: 14 }
                문서 2 → { id: 15 }
                */
                for (ScoreDoc hit : searcher.search(toQuery(tokens), topK).scoreDocs) {   //scoreDocs = [ {doc: 1, score: 2.31}, {doc: 2, score: 1.87} ]
                    //document(hit.doc)로 문서를 읽으면 {id: 14}가 나오고, getField(ID)로 id 칸을 골라 값(14)만 꺼냄. 결과 개수(최대 topK)만큼 반복
                    ids.add(searcher.storedFields().document(hit.doc).getField(ID).numericValue().longValue());   // hit.doc(색인에 넣은 순서 번호)로 문서를 찾아 저장해둔 할일 id를 꺼내 추가
                }
                return ids;
            }
        } catch (IOException e) {   // 메모리 색인이라 실제로는 거의 안 남
            throw new UncheckedIOException(e);
        }
    }

    // 사용자의 할일을 최근 것부터 넣음 → 점수가 같으면 Lucene이 먼저 넣은 문서를 앞에 둠
    private void index(Directory directory, Long userId) throws IOException {
        try (IndexWriter writer = new IndexWriter(directory, new IndexWriterConfig(ANALYZER))) {    //색인에 쓰는 도구 준비(위치, ANALYZER설정)
            jdbcTemplate.query("select id, title, coalesce(content, '') content from todo where user_id = ? order by id desc",  //특정 유저의 모든 할일을 읽어옴, coalesce(content, '')는 content칸이 null이면 빈문자열로 채움
                    rs -> {
                        Document doc = new Document();  //색인에 넣을 문서(StoredField: 색인x, 저장o -> 토큰 검색 결과로 돌려줄 id)(TextField: 색인o, Field.Store.NO: 저장x -> 토큰 검색용으로 사용)
                        doc.add(new StoredField(ID, rs.getLong("id"))); //id는 저장만(검색x, 결과에서 꺼내는 용도)
                        doc.add(new TextField(TITLE, rs.getString("title"), Field.Store.NO));   // 제목을 토큰화해서 검색 대상으로 추가 (원문 저장 X)
                        doc.add(new TextField(CONTENT, rs.getString("content"), Field.Store.NO));   // 내용을 토큰화해서 검색 대상으로 추가 (원문 저장 X)
                        try {
                            writer.addDocument(doc);    //문서를 색인에 추가
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    }, userId);
        }
    }

    // 단어마다 "제목에 있으면 x2, 내용에 있으면 x1"을 SHOULD(or)로 묶음. 문자열 파싱이 없어 입력의 특수문자에 안전
    private static BooleanQuery toQuery(List<String> tokens) {
        BooleanQuery.Builder builder = new BooleanQuery.Builder();  //여러조건을 하나로 묶음
        for (String token : tokens) {   //토큰마다 조건 2개씩 추가 갯수 tokens사이즈의 2배 만큼의 조건
            builder.add(new BoostQuery(new TermQuery(new Term(TITLE, token)), TITLE_BOOST), BooleanClause.Occur.SHOULD);    //제목에 토큰이 있으면 점수 2배 혹은
            builder.add(new TermQuery(new Term(CONTENT, token)), BooleanClause.Occur.SHOULD);   //내용에 토큰이 있으면 점수 1배 혹은
        }
        return builder.build();
    }

    /** 검색어를 색인과 같은 방식으로 쪼갬 (중복 제거, 최대 6개) */
    static List<String> tokenize(String query) {    //실제 요청 프롬프트를 본 ai가 input으로 넣은 파라메타(문자열) 토큰화
        if (query == null || query.isBlank()) {
            return List.of();
        }
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        try (TokenStream stream = ANALYZER.tokenStream(CONTENT, query)) {   //검색어를 ANALYZER에서 정한 방식으로 처리할 스트림
            CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);  //스트림이 현재 가리키는 토큰
            stream.reset(); //스트림 사용 시작(Lucene 필수 호출)
            while (stream.incrementToken() && tokens.size() < MAX_TOKENS) { //쿼리에서 골라낸 토큰들을 순회
                tokens.add(term.toString());    //토큰 맵에 쿼리에서 골라낸 토큰들을 최대 6개 추가함
            }
            stream.end();   //스트림 끝
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return List.copyOf(tokens);
    }
}
