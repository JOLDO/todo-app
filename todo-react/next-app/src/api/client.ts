//서버 요청을 보내는 공통함수

type ErrorResponse = {
  //객체로 정해 놓음(type은 data class같은 느낌)
  code: string;
  message: string;
  fieldErrors?: Record<string, string>; //키 타입이 string, 값 타입이 string인 객체, 없어도되는 인자
  remainingAttempts?: number;
};

//타입이 string이거나 null이다.
let accessToken: string | null = null; //let은 다시 넣을수 있는 변수 var와 같은 느낌

export function setAccessToken(token: string | null) {
  accessToken = token;
}

export function isLoggedIn() {
  return accessToken !== null;
}

let refreshing: Promise<boolean> | null = null; //외부에 있어야 동시에 진행시 응답을 같이 기다릴수 있음

export async function refreshAccessToken(): Promise<boolean> {
  if (!refreshing) {
    // refreshing에 Promise<boolean>으로 채우고 기다림  //그래서 동시에 requestRefresh를 호출하지 않게 함
    refreshing = (async (): Promise<boolean> => {
      try {
        const ok = await requestRefresh(); //토큰 갱신
        return ok;
      } catch (error) {
        console.error("토큰 갱신 실패:", error);
        return false;
      } finally {
        //성공하든 실패하든 끝나면 다음 갱신을 위해 null로 비움
        refreshing = null; //try나 catch에서 return을 하더라도 finally는 진행하고 return은 finally 직전 값으로 함
      }
    })();
  }

  // 3. 진행 중인 Promise를 돌려줘서 호출한 쪽이 결과를 기다리게 함
  return refreshing; //동시에 들어온 상황에서 좀더 늦게 들어온 거는 Promise<boolean>을 같이 기다리게 됨
}

async function requestRefresh() {
  try {
    const response = await fetch("/api/auth/refresh", { method: "POST" });
    if (!response.ok) {
      accessToken = null;
      return false;
    }
    const token = await response.json();
    accessToken = token.accessToken;
    return true;
  } catch {
    return false;
  }
}

async function refreshOrExpire() {
  if (!(await refreshAccessToken())) {
    location.replace("/login");
    throw new Error("로그인이 만료되었습니다. 다시 로그인하세요.");
  }
}

//unknown타입은 any타입이라고 보면 된다 아무거나 와도 됨
export async function api<T>(
  method: string,
  path: string,
  body?: unknown,
  retried = false,
): Promise<T> {
  //Promise는 Future처럼 나중에 오는 결과를 받는데 그래서 async/await과 씀
  const headers: Record<string, string> = {}; //const는 한번 넣으면 다시 못 넣는 변수 val과 같은 느낌
  if (accessToken !== null) {
    headers["Authorization"] = `Bearer ${accessToken}`;
  }
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }

  let response: Response;
  try {
    //fetch는 요청 함수
    response = await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body), //json형태를 string형태로 변환
    });
  } catch {
    throw new Error("서버에 연결할 수 없습니다.");
  }

  //요청을 하고 응답이 401이고 재시도 안했고 auth가 아니었을때
  //(/api/auth/ 요청에서 나는 401은 토큰 만료가 아니라 /api/auth/login의 비밀번호가 틀렸다는 말이라서)
  if (response.status === 401 && !retried && !path.startsWith("/api/auth/")) {
    await refreshOrExpire(); //동시에 진행했다면 순차적으로 true가 들어오면 다시
    return await api<T>(method, path, body, true); //각자 요청했던 요청을 다시 진행함
  }

  const text = await response.text(); //await인 이유는 stream에서 처럼 바이트로 나눠서 오기에 다 오지 않았을 수도 있어서
  if (!response.ok) {
    throw new Error(toErrorMessage(response.status, text));
  }
  return text === "" ? (undefined as T) : JSON.parse(text); //string형태를 json형태로 만듦
}

export async function apiStream(
  path: string,
  body: unknown,
  retried = false,
): Promise<ReadableStream<Uint8Array<ArrayBuffer>>> {
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };
  if (accessToken !== null) {
    headers["Authorization"] = `Bearer ${accessToken}`;
  }

  let response: Response;
  try {
    response = await fetch(path, {
      method: "POST",
      headers,
      body: JSON.stringify(body),
    });
  } catch {
    throw new Error("서버에 연결할 수 없습니다.");
  }

  if (response.status === 401 && !retried) {
    await refreshOrExpire();
    return await apiStream(path, body, true);
  }

  if (!response.ok) {
    throw new Error(toErrorMessage(response.status, await response.text()));
  }
  return response.body!; //이거는 json으로 변경하는 부분이 없어서 바이트
}

function toErrorMessage(status: number, text: string): string {
  let error: ErrorResponse;
  try {
    error = JSON.parse(text);
  } catch {
    return `서버 오류가 발생했습니다. (${status})`;
  }
  if (error.fieldErrors && Object.keys(error.fieldErrors).length > 0) {
    return Object.values(error.fieldErrors).join("\n");
  }
  if (error.remainingAttempts !== undefined) {
    //remainingAttempts라는 키가 들어있는 객체라면
    return `${error.message}\n남은 시도: ${error.remainingAttempts}회`;
  }
  return error.message;
}
