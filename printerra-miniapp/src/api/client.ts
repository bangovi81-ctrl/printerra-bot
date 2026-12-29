import type { AccessDirectory, Role, Create, Edit, Filter, Login, Order, OrderFile, Page, Status, User } from "./types";
export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message); this.name = "ApiError"; }
}
async function call(path: string, token?: string, options: RequestInit = {}): Promise<Response> {
  const headers = new Headers(options.headers);
  if (token) headers.set("Authorization", "Bearer " + token);
  let response: Response;
  try { response = await fetch(path, { ...options, headers, cache: "no-store" }); }
  catch (err) {
    if (err instanceof DOMException && err.name === "AbortError") throw err;
    throw new Error("Нет связи с сервером. Проверьте подключение и повторите.");
  }
  if (!response.ok) {
    let detail = "";
    try { const body = await response.json(); detail = typeof body.detail === "string" ? body.detail : ""; } catch { /* non-JSON proxy error */ }
    const fallback: Record<number,string> = { 400:"Проверьте заполнение полей.",401:"Сессия истекла. Войдите снова.",403:"Недостаточно прав.",404:"Не найдено.",409:"Конфликт данных.",413:"Размер файлов превышает лимит.",502:"Сервис временно недоступен.",503:"Сервис временно недоступен." };
    throw new ApiError(response.status, detail || fallback[response.status] || "Ошибка сервера ("+response.status+").");
  }
  return response;
}
const json = (body: unknown, method: string) => ({ method, headers: {"Content-Type": "application/json"}, body: JSON.stringify(body) });
const auth = "/api/v1/auth", orders = "/api/v1/orders";
export const login = async (initData: string): Promise<Login> => (await call(auth+"/telegram", undefined, json({ initData }, "POST"))).json();
export const me = async (token: string): Promise<User> => (await call(auth+"/me", token)).json();
export const listOrders = async (token: string, status: Filter, page: number, signal?: AbortSignal): Promise<Page> =>
  (await call(orders+"?"+new URLSearchParams({status, page:String(page)}), token, {signal})).json();
export const getOrder = async (token: string, id: number): Promise<Order> => (await call(orders+"/"+id, token)).json();
export async function createOrder(token: string, metadata: Create, files: File[]): Promise<Order> {
  const form = new FormData();
  form.append("metadata", new Blob([JSON.stringify(metadata)], {type:"application/json"}), "metadata.json");
  files.forEach(file => form.append("files", file, file.name));
  return (await call(orders, token, {method:"POST",body:form})).json();
}
export const editOrder = async (token:string,id:number,body:Edit):Promise<Order> => (await call(orders+"/"+id,token,json(body,"PATCH"))).json();
export const changeStatus = async (token:string,id:number,status:Status):Promise<Order> => (await call(orders+"/"+id+"/status",token,json({status},"PATCH"))).json();
export async function deleteOrder(token:string,id:number):Promise<void> { await call(orders+"/"+id,token,{method:"DELETE"}); }
const filePath = (id: number, file: OrderFile) => orders+"/"+id+"/files/"+encodeURIComponent(file.fileId);
export async function fetchOrderFile(token: string, id: number, file: OrderFile, signal?: AbortSignal): Promise<Response> {
  return call(filePath(id,file),token,{signal});
}
export type DownloadTicket = { path: string; expiresInSeconds: number };
export async function createDownloadTicket(token: string, id: number, file: OrderFile): Promise<DownloadTicket> {
  return (await call(filePath(id,file)+"/download-ticket",token,{method:"POST"})).json();
}
export const errorMessage = (err: unknown) => err instanceof Error ? err.message : "Неизвестная ошибка";

const admin=auth+"/admin";
export const listAccessUsers=async(token:string,signal?:AbortSignal):Promise<AccessDirectory>=>
  (await call(admin+"/users",token,{signal})).json();
export async function addAccessUser(token:string,telegramId:string,role:Role):Promise<void>{
  await call(admin+"/users",token,json({telegramId,role},"POST"));
}
export async function changeAccessRole(token:string,id:string,role:Role):Promise<void>{
  await call(admin+"/users/"+encodeURIComponent(id),token,json({role},"PATCH"));
}
export async function removeAccessUser(token:string,id:string):Promise<void>{
  await call(admin+"/users/"+encodeURIComponent(id),token,{method:"DELETE"});
}
export async function setDefaultExecutor(token:string,telegramId:string):Promise<void>{
  await call(admin+"/default-executor",token,json({telegramId},"PUT"));
}
