import { api, apiStream } from "./client";
import type { TodoResponse } from "./todo";

export type PendingActionResponse = {
  id: string;
  type: string;
  targetId: number;
  summary: string;
  expiresAt: string;
};

export type ChatReply = {
  conversationId: string;
  reply: string;
  changedTodos: TodoResponse[];
  deletedTodoIds: number[];
  pendingActions: PendingActionResponse[];
  remaining: number;
};

export type ConversationResponse = {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
};

export type ChatMessageResponse = {
  role: string;
  text: string;
};

export type ChatEvent =
  | { type: "start"; conversationId: string; remaining: number }
  | { type: "tool"; name: string; label: string }
  | { type: "delta"; text: string }
  | { type: "done"; reply: ChatReply }
  | { type: "error"; code: string; message: string };

export async function* streamChat( //function*은 async*처럼 yield로 여러번 나눠서 내보내는 함수
  conversationId: string | null,
  message: string,
): AsyncGenerator<ChatEvent> {
  //async function*의 반환 타입으로 chatevent를 하나씩 기다려가며 여러변 보낸다는 뜻
  //스트림으로 읽어오지 않고 byte로 읽어옴
  const body = await apiStream("/api/chat/stream", { conversationId, message });
  //파이프를 연결해 흘러들어오는 바이트를 글자 형태로 만들어 꺼내쓸수 있는 리더를 만듦
  const reader = body.pipeThrough(new TextDecoderStream()).getReader();

  let buffer = "";
  let eventName = "";
  while (true) {
    //브라우저에서 done을 달아서 받아온다.
    /*
    { done: false, value: "event:delta\ndata: {\"text\":\"안녕\"}\n\n" }
    { done: true, value: undefined }
    스프링에서도 안넣어준 done이 브라우저에선 실려서 온다.
    */
    const { done, value } = await reader.read();
    if (done) {
      break;
    }
    buffer += value;
    const lines = buffer.split("\n"); //서버에서 상황에따라 한조각씩 오기때문에 어떻게 될지 몰라서 \n으로 구분해서 잘라야 한다. 즉 한번에 하나의 이벤트 전체가 안올수도 있다.
    buffer = lines.pop()!;

    for (const line of lines) {
      if (line.startsWith("event:")) {
        eventName = line.substring("event:".length).trim();
      } else if (line.startsWith("data:")) {
        const data = JSON.parse(line.substring("data:".length)); //json형태로 바꿔서 넣음
        if (eventName === "done") {
          yield { type: "done", reply: data }; //던은 마지막에 답변 텍스트들을 한친것과 여러 데이터를 담은 객체 형태로 반환
        } else {
          yield { type: eventName, ...data }; //그냥 반환하기때문에 그냥 그대로 넣음
        }
      }
    }
  }
}

export async function confirmAction(actionId: string) {
  await api<void>("POST", `/api/chat/actions/${actionId}/confirm`);
}

export async function getConversations() {
  //대화창 전체를 읽음
  return await api<ConversationResponse[]>("GET", "/api/chat/conversations");
}

export async function getMessages(conversationId: string) {
  //대화창 전체 중 특정 대화창을 읽음
  return await api<ChatMessageResponse[]>(
    "GET",
    `/api/chat/conversations/${conversationId}`,
  );
}

export async function deleteConversation(conversationId: string) {
  //특정 대화창 삭제
  await api<void>("DELETE", `/api/chat/conversations/${conversationId}`);
}
