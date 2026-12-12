"use client";

import { use, useEffect, useRef, useState } from "react";
import type { SubmitEvent } from "react";
import Link from "next/link";
import Markdown from "react-markdown";
import { useRouter } from "next/navigation";
import { confirmAction, getMessages, streamChat } from "@/api/chat";
import type { PendingActionResponse } from "@/api/chat";

type ChatMessage = {
  id: number;
  isMine: boolean;
  text: string;
  toolLabel: string | null;
  pendingActions: PendingActionResponse[];
};

//내가 대화를 요청으로 보내면 그때 서버에서 대화창을 만들어서 저장후 거기에 대화내용을 넣는다. 응답을 내용도 대화창에 담고,
//즉, 대화창과 그 내용은 자동으로 저장됨
//searchParams로 쿼리 파람을 쓰는 이유는 뒤에 conversation을 붙이든 말든 같은 화면을 그릴거고 안붙었으면 새 대화창이기 때문
export default function ChatPage({ searchParams }: PageProps<"/chat">) {
  ///chat?conversation=1
  const conversation = use(searchParams).conversation; //대화창 고르는 화면에서 conversation을 보내주기 (/chat?conversation=1)때문에 새 대화에는 conversation이 없음(/chat)
  const openedId = typeof conversation === "string" ? conversation : null;
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false); //useState는 값이 변경되면 화면을 다시 랜더함, setState로 값을 변경
  const conversationId = useRef<string | null>(null);
  const nextId = useRef(0); //값이 변해도 화면을 랜더 하지 않음 //값을 직접 대입해서 변경함 ,useRef는 안에 있는 current값을 제어해야 함
  const bottom = useRef<HTMLDivElement>(null); //dom의 값 참조
  const router = useRouter();

  useEffect(() => {
    if (openedId === null || openedId === conversationId.current) {
      return;
    }
    async function load(id: string) {
      try {
        const history = await getMessages(id);
        conversationId.current = id;
        setMessages(
          history.map((m) => ({
            id: nextId.current++,
            isMine: m.role === "USER",
            text: m.text,
            toolLabel: null,
            pendingActions: [],
          })),
        );
      } catch (e) {
        alert((e as Error).message);
      }
    }
    load(openedId);
  }, [openedId]);

  useEffect(() => {
    bottom.current?.scrollIntoView(); //div 태그에 ref={bottom}로 bottom.current으로 받을수 있고, 메시지가 늘어나면(변경되면) 스크롤이 보이게 함
  }, [messages]);

  function updateBot(botId: number, change: (bot: ChatMessage) => ChatMessage) {
    //체인지는 여기서 바로 받는 매게변수와 반환형태를 만들어서 사용할때 어떻게 반환할때 정한다.
    //prev로 사용하는 이유는 messages로 저장된걸 그대로 쓰면 이 함수를 사용하는 함수에에서 시작전에 저장되어있던 messages를 기준으로 읽어옴
    setMessages((prev) => prev.map((m) => (m.id === botId ? change(m) : m))); //체인지를 언제 사용할지 정함
  }

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = input;
    if (text.trim() === "" || sending) {
      return;
    }

    const myMessage: ChatMessage = {
      id: nextId.current++,
      isMine: true,
      text,
      toolLabel: null,
      pendingActions: [],
    };
    const botId = nextId.current++;
    const bot: ChatMessage = {
      id: botId,
      isMine: false,
      text: "",
      toolLabel: null,
      pendingActions: [],
    };
    setMessages((prev) => [...prev, myMessage, bot]); //이전꺼 뒤에 그대로 my,bot메시지를 붙임(배열.push가 있지만 같은 주소(같은 배열)기때문에 변화가 없다고 할수도 있기 때문에 이전꺼에 붙여 새로운 배열을 만듦
    setInput("");
    setSending(true);

    try {
      for await (const chatEvent of streamChat(conversationId.current, text)) {
        if (chatEvent.type === "start") {
          conversationId.current = chatEvent.conversationId;
          router.replace(`/chat?conversation=${chatEvent.conversationId}`); //대화창 id가 생기면 주소를 갱신해준다. 화면이동은 없다 왜냐면 next는 ?이전이 경로만 보기 때문에
        } else if (chatEvent.type === "tool") {
          updateBot(botId, (m) => ({ ...m, toolLabel: chatEvent.label })); //bot id가 같은 메시지에서 툴라벨만 변경
        } else if (chatEvent.type === "delta") {
          updateBot(botId, (m) => ({ ...m, text: m.text + chatEvent.text }));
        } else if (chatEvent.type === "done") {
          updateBot(botId, (m) => ({
            ...m,
            text: chatEvent.reply.reply,
            toolLabel: null,
            pendingActions: chatEvent.reply.pendingActions,
          }));
        } else if (chatEvent.type === "error") {
          updateBot(botId, (m) => ({
            ...m,
            text: chatEvent.message,
            toolLabel: null,
          }));
        }
      }
    } catch (e) {
      updateBot(botId, (m) => ({
        ...m,
        text: (e as Error).message,
        toolLabel: null,
      }));
    } finally {
      setSending(false);
    }
  }

  async function handleConfirm(
    message: ChatMessage,
    action: PendingActionResponse,
  ) {
    try {
      await confirmAction(action.id);
    } catch (e) {
      alert((e as Error).message);
      return;
    }
    updateBot(message.id, (m) => ({
      ...m,
      pendingActions: m.pendingActions.filter((a) => a.id !== action.id), //확인 안누른 것만 남김
    }));
    const doneMessage: ChatMessage = {
      id: nextId.current++,
      isMine: false,
      text: `${action.summary} 완료`,
      toolLabel: null,
      pendingActions: [],
    };
    setMessages((prev) => [...prev, doneMessage]); //완료했다는 메시지 남김
  }

  function handleNewConversation() {
    conversationId.current = null;
    setMessages([]);
    router.push("/chat"); //뒤로가기로 이전에 보던 대화창으로 돌아갈수 있게 push로 스택을 쌓는다.
  }

  // 클래스네임
  // []: 정해진 값 말고 직접 값을 넣을 때 (예: max-w-[280px])
  // sticky bottom-20: 스크롤해도 화면 아래에서 80px 위(탭 줄 바로 위)에 붙어 있음
  // shrink-0: 입력칸이 넓어져도 버튼이 줄어들지 않음
  // justify-end: 오른쪽 끝으로 붙임, bg-transparent: 배경 없음(글자만 있는 버튼), px-3: 좌우 안쪽 여백 12px
  // text-sm: 글씨 14px, font-medium: 약간 굵게, text-[#6750A4]: 보라 글자
  // max-w-[280px]: 최대 너비 280px, rounded-2xl: 둥근 모서리 16px, p-3: 사방 안쪽 여백 12px
  // bg-[#D6E9FF]: 내 말풍선 연하늘, bg-[#F1F1F1]: 봇 말풍선 연회색, text-[15px] text-[#222222]: 글씨 15px 진회색
  // mb-1: 아래 바깥 여백 4px, text-xs text-[#777777]: 글씨 12px 회색, mt-2: 위 바깥 여백 8px, block: 버튼이 한 줄씩 차지(세로로 쌓임)
  return (
    <div className="flex flex-col gap-2">
      <div className="flex justify-end">
        <button
          onClick={handleNewConversation}
          disabled={sending}
          className="bg-transparent px-3 text-[#6750A4]"
        >
          새 대화
        </button>
        <Link
          href="/chat/conversations"
          className="px-3 py-2.5 text-sm font-medium text-[#6750A4]"
        >
          대화 목록
        </Link>
      </div>
      {messages.map((message) => (
        <div
          key={message.id}
          className={`flex flex-col ${message.isMine ? "items-end" : "items-start"}`}
        >
          <div
            className={`max-w-[280px] rounded-2xl p-3 text-[15px] text-[#222222] ${message.isMine ? "bg-[#D6E9FF]" : "bg-[#F1F1F1]"}`}
          >
            {message.toolLabel !== null && (
              <p className="mb-1 text-xs text-[#777777]">{message.toolLabel}</p>
            )}
            {message.isMine ? (
              <p style={{ whiteSpace: "pre-line" }}>{message.text}</p>
            ) : (
              <Markdown>{message.text}</Markdown>
            )}
            {message.pendingActions.map((action) => (
              <button
                key={action.id}
                onClick={() => handleConfirm(message, action)}
                className="mt-2 block"
              >
                확인: {action.summary}
              </button>
            ))}
          </div>
        </div>
      ))}
      {/* div가 쌓여서 스크롤이 되기때문에 스크롤을 위해 ref를 등록 */}
      <div ref={bottom} />
      <form
        onSubmit={handleSubmit}
        className="sticky bottom-20 flex gap-2 bg-white py-3"
      >
        <input
          placeholder="메시지 입력"
          value={input}
          onChange={(event) => setInput(event.target.value)}
        />
        <button type="submit" disabled={sending} className="shrink-0">
          전송
        </button>
      </form>
    </div>
  );
}
