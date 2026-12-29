import {createDownloadTicket,fetchOrderFile} from "./client";
import type {OrderFile} from "./types";
import {telegram} from "../telegram";

// Explicit image-only formats. Documents (PDF/AI/PSD/EPS, Office, archives) are not previews.
// Some browsers cannot decode TIFF, HEIC or JXL: those show a readable fallback.
const imageTypes: Record<string,string> = {
  png:"image/png",apng:"image/apng",jpg:"image/jpeg",jpeg:"image/jpeg",jpe:"image/jpeg",
  svg:"image/svg+xml",webp:"image/webp",gif:"image/gif",bmp:"image/bmp",ico:"image/x-icon",
  avif:"image/avif",tif:"image/tiff",tiff:"image/tiff",heic:"image/heic",heif:"image/heif",
  jxl:"image/jxl"
};
export function imageMime(name: string): string | undefined {
  const ext = name.trim().toLowerCase().match(/\.([a-z0-9]+)$/)?.[1];
  return ext && Object.hasOwn(imageTypes,ext) ? imageTypes[ext] : undefined;
}
export async function previewImage(token:string,id:number,file:OrderFile,signal:AbortSignal):Promise<Blob> {
  const mime=imageMime(file.originalName);
  if(!mime)throw Error("Этот формат не предназначен для предпросмотра.");
  const response=await fetchOrderFile(token,id,file,signal);
  // Original endpoint deliberately uses octet-stream. Re-label for <img>, never render markup inline.
  return new Blob([await response.blob()],{type:mime});
}

type SaveHandle = {createWritable:()=>Promise<WritableStream<Uint8Array>>};
type SavePicker = (options:{suggestedName:string})=>Promise<SaveHandle>;
export type PreparedDownload = {url:string;expiresAt:number};
export type DownloadResult = "saved" | "cancelled" | "prepared";

export async function prepareDownload(token:string,id:number,file:OrderFile):Promise<PreparedDownload> {
  const requestedAt=Date.now();
  const ticket=await createDownloadTicket(token,id,file);
  if(!/^\/api\/v1\/orders\/downloads\/[A-Za-z0-9_-]{43}$/.test(ticket.path))
    throw Error("Сервер вернул некорректную ссылку на файл.");
  const url=new URL(ticket.path,window.location.origin);
  if(!Number.isFinite(ticket.expiresInSeconds)||ticket.expiresInSeconds<=0||ticket.expiresInSeconds>300)
    throw Error("Сервер вернул некорректный срок действия ссылки.");
  return {url:url.href,expiresAt:requestedAt+ticket.expiresInSeconds*1000};
}
export function supportsNativeDownload():boolean {
  return Boolean(telegram?.initData && telegram.downloadFile && telegram.isVersionAtLeast?.("8.0")
    && location.protocol==="https:");
}
export function requestNativeDownload(download:PreparedDownload,name:string,onResult:(accepted:boolean)=>void):boolean {
  if(!supportsNativeDownload() || Date.now()>=download.expiresAt)return false;
  try {
    telegram!.downloadFile!({url:download.url,file_name:name},onResult);
    return true;
  } catch { return false; }
}
export function openPreparedDownload(download:PreparedDownload,name:string):void {
  if(Date.now()>=download.expiresAt)throw Error("Ссылка истекла. Нажмите «Скачать» ещё раз.");
  if(telegram?.initData && telegram.openLink && /^https:\/\//.test(download.url)) {
    telegram.openLink(download.url);
    return;
  }
  const link=document.createElement("a");
  link.href=download.url;link.download=name;link.rel="noreferrer";
  // Leave order data in the current tab, even if a server error occurs.
  link.target="_blank";
  document.body.append(link);link.click();link.remove();
}

export async function saveInBrowser(token:string,id:number,file:OrderFile):Promise<DownloadResult> {
  const picker=(window as Window & {showSaveFilePicker?:SavePicker}).showSaveFilePicker;
  const desktopTelegram=Boolean(telegram?.platform && ["tdesktop","macos","unigram","weba","webk","web"].includes(telegram.platform));
  if(!window.isSecureContext||!picker||(telegram?.initData&&!desktopTelegram))return "prepared";
  let handle:SaveHandle;
  try {
    // Called before the first network await, during the original user gesture.
    handle=await picker.call(window,{suggestedName:file.originalName});
  } catch(e) {
    if(e instanceof DOMException&&e.name==="AbortError")return "cancelled";
    if(e instanceof DOMException&&["SecurityError","NotSupportedError","NotAllowedError"].includes(e.name))return "prepared";
    throw e;
  }
  const response=await fetchOrderFile(token,id,file);
  if(!response.body)throw Error("Сервер не вернул содержимое файла.");
  const writable=await handle.createWritable();
  // pipeTo closes on success and aborts the writable if the HTTP stream fails.
  await response.body.pipeTo(writable);
  return "saved";
}
