package com.todo.todo_xml.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class EncryptedCookieJar(context: Context) : CookieJar {
    private val prefs = context.getSharedPreferences("cookies", Context.MODE_PRIVATE)
    private val cookies = load()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {    //응답에 Set-Cookie가 있을때 Okhttp가 부름
        for (cookie in cookies) {
            this.cookies.removeAll { it.name == cookie.name }   //같은 이름(refreshToken)의 예전 쿠키를 지우고
            this.cookies.add(cookie)    //새로운 쿠키를 넣음
        }
        save()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {   //요청 보내기 전에 Okhttp가 부름
        val now = System.currentTimeMillis()
        if (cookies.removeAll { it.expiresAt < now }) save()    //만료된 쿠키를 지우고, 지운게 있으면 파일에도 반영
        return cookies.filter { it.matches(url) }   //쿠키의 domain·path·secure가 요청 url에 맞는 것만 실어줌 (path는 앞부분 일치)
    }

    private fun save() {
        val now = System.currentTimeMillis()
        val text = cookies.filter { it.persistent && it.expiresAt >= now }   //쿠키에 만료시각이 정해져있고(max-age), 아직 만료되지 않은 쿠키만
            .joinToString("\n") { "${it.domain}\t$it" } //10.0.2.2        refreshToken=abc123...; expires=Sat, 19 Dec 2026 03:27:19 GMT; path=/api/auth; httponly 이렇게 하나의 토큰정보를 한줄씩
        prefs.edit().putString(KEY_COOKIES, encrypt(text)).apply()  //암호화 해서 내부저장소에 저장, cookies라는 키로 저장
    }

    private fun load(): MutableList<Cookie> {
        val saved = prefs.getString(KEY_COOKIES, null) ?: return mutableListOf()    //저장되어있던 cookies라는 키의 값
        return try {
            decrypt(saved).lines()  //줄단위(토큰 하나씩)로 복호화
                .filter { it.isNotBlank() }
                .mapNotNull { line ->   //null이 아닐때 맵핑 한다.
                    val (domain, setCookie) = line.split("\t", limit = 2)   //it.domain과 it.toString()을 가각의 변수에 나눔
                    Cookie.parse(   //setCookie변수를 Cookie객체로 변환
                        HttpUrl.Builder().scheme("http").host(domain).build(),  //http://10.0.2.2를 주소로 만듦 domain이 10.0.2.2이라서
                        setCookie
                    )
                }
                .toMutableList()    //MutableList로
        } catch (e: Exception) {
            prefs.edit().remove(KEY_COOKIES).apply()    //복호화 실패시 쿠키들을 다 날려버림
            mutableListOf()
        }
    }

    private fun encrypt(text: String): String { //암호화
        val cipher = Cipher.getInstance(TRANSFORMATION) //"AES/GCM/NoPadding" 방식으로 암호화·복호화하는 Cipher 객체를 만듦
        cipher.init(Cipher.ENCRYPT_MODE, key()) //암호화 모드로, "cookie_key" 키를 써서 준비    //(이때 IV 12바이트가 무작위로 만들어져 cipher.iv에 들어감)
        return Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP)    //[IV 12바이트][암호문]를 문자로
    }

    private fun decrypt(saved: String): String {    //복호화
        val bytes = Base64.decode(saved, Base64.NO_WRAP)    //[IV 12바이트][암호문]형태의 바이트로
        val cipher = Cipher.getInstance(TRANSFORMATION) //"AES/GCM/NoPadding" 방식으로 암호화·복호화하는 Cipher 객체를 만듦
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV_SIZE))   //복호화 모드, "cookie_key" 키 사용, bytes의 0번째부터 12바이트를 IV로 씀 (128은 위조 검사값 길이, 비트 단위)
        return String(cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE)) //bytes의 12번째부터 끝까지(암호문)를 복호화
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }  //키스토아 사용
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it } //키스토어로 시크릿키를 만듬    //시크릿키가 없으면 아래로 진행해서 키를 만들고, 있으면 그 키를 반환해줌
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE) //AES키를 만들 준비
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)  //암호화, 복호화 목적
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)    //GCM방식에만 쓸수 있게
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)   //패딩 없이
                .build()    //TRANSFORMATION = "AES/GCM/NoPadding" AES로 GCM방식으로 Padding없이
        )
        return generator.generateKey()  //키스토어 안에 KEY_ALIAS이름으로 키 생성
    }

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "cookie_key"
        private const val KEY_COOKIES = "cookies"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
    }
}
