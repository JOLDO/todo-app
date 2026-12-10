self.addEventListener("notificationclick", (event) => {
  //알림을 클릭하면 이벤트 발생
  event.stopImmediatePropagation(); //이 이벤트가 다른곳으로 퍼져 나가지 않게 함
  event.notification.close(); //알림을 닫음

  /*
  1. 백그라운드에서 Firebase가 자동으로 띄운 알림
  event.notification.data = { FCM_MSG: { data: { todoId: "1724", notificationId: "9" }, ... } }

  2. 화면을 보고 있을 때 listenPush에서 직접 띄운 알림
  event.notification.data = { todoId: "1724", notificationId: "9" }
  */
  const data =
    event.notification.data?.FCM_MSG?.data ?? event.notification.data ?? {};
  const url =
    data.todoId && data.todoId !== "null" //data.todoId가 null이 아니고 null글자가 아닐때 즉, 할일이 있는 알림이면
      ? `/todos/${data.todoId}?notification=${data.notificationId}` //그 할일 상세 주소, ?notification=은 상세 화면에서 읽음 처리할 알림 id
      : "/notifications"; //할일이 없는 알림이면 알림 목록 주소
  event.waitUntil(clients.openWindow(url)); //그 주소로 새 창을 열고, 창이 열릴 때까지 서비스 워커(브라우저가 웹페이지와 따로 뒤에서 돌려주는 파일(public/firebase-messaging-sw.js))가 꺼지지 않게 기다림
});

importScripts(
  "https://www.gstatic.com/firebasejs/13.5.0/firebase-app-compat.js",
);
importScripts(
  "https://www.gstatic.com/firebasejs/13.5.0/firebase-messaging-compat.js",
);

//화면이 안떠있을때 푸시를 받아서 알림을 띄우는 파일로 public/firebase-messaging-sw.js로 경로가 정해져있음
const params = new URL(location.href).searchParams;

firebase.initializeApp({
  apiKey: params.get("apiKey"),
  authDomain: params.get("authDomain"),
  projectId: params.get("projectId"),
  storageBucket: params.get("storageBucket"),
  messagingSenderId: params.get("messagingSenderId"),
  appId: params.get("appId"),
});

firebase.messaging();
