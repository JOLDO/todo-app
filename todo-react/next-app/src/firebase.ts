import { initializeApp } from "firebase/app";
import { getId, getInstallations } from "firebase/installations";
import {
  getMessaging,
  isSupported,
  onMessage,
  onRegistered,
  register,
  unregister,
} from "firebase/messaging";

const firebaseConfig = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY!,
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN!,
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID!,
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET!,
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID!,
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID!,
};

const vapidKey = process.env.NEXT_PUBLIC_FIREBASE_VAPID_KEY!;

const app = initializeApp(firebaseConfig);

export async function startPush(onFid: (fid: string) => void) {
  if (!(await isSupported())) {
    //브라우저가 웹 푸시를 지원하는지
    return;
  }
  if ((await Notification.requestPermission()) !== "granted") {
    //알림 권한 묻기
    return;
  }
  const serviceWorkerRegistration = await navigator.serviceWorker.register(
    //서비스 워커에 public/firebase-messaging-sw.js 등록
    `/firebase-messaging-sw.js?${new URLSearchParams(firebaseConfig)}`, //설정값을 주소 뒤에 ?apiKey=...&projectId=...로 붙임
  );
  const messaging = getMessaging(app); //초기화한 Firebase 앱에서 메시징(FCM) 기능을 꺼냄
  onRegistered(messaging, onFid); //FCM 등록이 끝나 FID가 나오면 onFid(fid)를 불러달라고 미리 걸어둠
  await register(messaging, { vapidKey, serviceWorkerRegistration }); //VAPID 키와 서비스 워커로 브라우저를 FCM에 등록, FID는 위의 onRegistered로 옴
}

export async function stopPush() {
  if (!(await isSupported())) {
    return;
  }
  await unregister(getMessaging(app));
}

export async function getFid() {
  //브라우저의 FID를 꺼냄
  return await getId(getInstallations(app));
}

//화면을 보고 있을 때 서버에서 알림이 오면, 화면에 알림을 띄우고 탭의 알림 숫자를 다시 받음((main)layout.tsx에서 전달 받은 함수)
export function listenPush(onReceived: () => void) {
  try {
    return onMessage(getMessaging(app), async (payload) => {
      //서버에서 알림이 오면 실행, payload = 서버가 보낸 알림 내용
      const registration = await navigator.serviceWorker.getRegistration(
        //알림 띄우는 파일(firebase-messaging-sw.js)을 가져옴
        "/firebase-messaging-sw.js",
      );
      await registration?.showNotification(payload.notification?.title ?? "", {
        //알림 띄우기: 제목
        body: payload.notification?.body, //알림 띄우기: 내용
        data: payload.data, //알림을 눌렀을 때 어느 할일로 갈지 알려줄 id들
      });
      onReceived(); //탭의 알림 숫자 다시 받기((main)layout.tsx에서 전달 받은 함수)
    });
  } catch {
    //알림을 못 쓰는 브라우저면
    return () => {}; //아무것도 안 함
  }
}
