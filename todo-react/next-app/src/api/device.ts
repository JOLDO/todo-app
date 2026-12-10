import { api } from "./client";
import { getFid, startPush, stopPush } from "@/firebase";

export async function registerPush() {
  try {
    await startPush(async (fid) => {
      //FID등록 후 db에 저장
      try {
        await api<void>("POST", "/api/devices", { token: fid });
      } catch {}
    });
  } catch {}
}

export async function unregisterPush() {
  try {
    const fid = await getFid();
    await api<void>("DELETE", "/api/devices", { token: fid }); //FID를 db에서 제거 후 등록해제
    await stopPush();
  } catch {}
}
