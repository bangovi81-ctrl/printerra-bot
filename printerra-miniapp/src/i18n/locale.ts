import {romanian} from "./messages";
import type {PrintSize} from "../api/types";
export type Language = "ru" | "ro";
export const LANGUAGE_STORAGE_KEY = "printerra.language";
export const DEFAULT_LANGUAGE: Language = "ro";
export type Values = Readonly<Record<string,string|number>>;
export function parseLanguage(value:unknown): Language|null {
  return value==="ru"||value==="ro"?value:null;
}
export function readLanguage(storage:Pick<Storage,"getItem">):Language {
  try{return parseLanguage(storage.getItem(LANGUAGE_STORAGE_KEY))??DEFAULT_LANGUAGE;}
  catch{return DEFAULT_LANGUAGE;}
}
export function text(language:Language,message:string,values:Values={}):string {
  const template=language==="ro"&&Object.hasOwn(romanian,message)?romanian[message]:message;
  return template.replace(/\{([a-zA-Z0-9_]+)\}/g,(original,key:string)=>Object.hasOwn(values,key)?String(values[key]):original);
}
export function errorText(language:Language,message:string):string {
  if(!message||language==="ru")return message;
  if(Object.hasOwn(romanian,message))return romanian[message];
  const status=/^Ошибка сервера \((\d{3})\)\.$/.exec(message);
  if(status)return text(language,"Ошибка сервера ({status}).",{status:status[1]});
  const missing=/^Пользователь не найден: (\d+)$/.exec(message);
  if(missing)return text(language,"Пользователь не найден: {id}",{id:missing[1]});
  if(message.startsWith("Недопустимое значение"))return text(language,"Недопустимое значение");
  if(message.endsWith("не может быть пустым"))return text(language,"Поле не может быть пустым");
  // Do not expose untranslated/unknown server responses or low-level browser exceptions.
  return text(language,"Не удалось выполнить операцию. Попробуйте ещё раз.");
}
export const intlLocale=(language:Language)=>language==="ro"?"ro-MD":"ru-RU";
export function sizeText(language:Language,size:PrintSize):string {
  if(size.format==="HEIGHT_MM")return text(language,"Высота: {height} мм",{height:size.heightMm??"—"});
  if(size.format==="NOT_APPLICABLE")return text(language,"Не требуется");
  if(size.format==="CUSTOM"&&size.widthMm!==null&&size.heightMm!==null){
    return size.widthMm+" × "+size.heightMm+" "+text(language,"мм");
  }
  return size.format==="CUSTOM"?text(language,"Свой"):size.format;
}
export function byteText(language:Language,n:number,forceMB=false):string {
  const kb=!forceMB&&n<1_000_000;
  const value=kb?Math.ceil(n/1000):n/1_000_000;
  return new Intl.NumberFormat(intlLocale(language),{maximumFractionDigits:kb?0:forceMB?2:1,minimumFractionDigits:kb?0:forceMB?2:1}).format(value)+" "+text(language,kb?"КБ":"МБ");
}
