import {createContext,useContext,useLayoutEffect,useMemo,useState,type ReactNode} from "react";
import {DEFAULT_LANGUAGE,LANGUAGE_STORAGE_KEY,readLanguage,text,errorText,sizeText,byteText,type Language,type Values} from "./locale";
import type {PrintSize} from "../api/types";

type I18n={
  language:Language;
  setLanguage:(language:Language)=>void;
  t:(message:string,values?:Values)=>string;
  error:(message:string)=>string;
  size:(value:PrintSize)=>string;
  bytes:(value:number,forceMB?:boolean)=>string;
};
const Context=createContext<I18n|null>(null);
function initialLanguage(){
  try{return readLanguage(window.localStorage);}catch{return DEFAULT_LANGUAGE;}
}
export function LanguageProvider({children}:{children:ReactNode}){
  const [language,setLanguageState]=useState<Language>(initialLanguage);
  useLayoutEffect(()=>{
    document.documentElement.lang=language;
    document.title=text(language,"Printerra — заказы DTF");
  },[language]);
  const value=useMemo<I18n>(()=>({
    language,
    setLanguage:(next)=>{
      setLanguageState(next);
      try{window.localStorage.setItem(LANGUAGE_STORAGE_KEY,next);}catch{/* the current session still remembers it */}
    },
    t:(message,values)=>text(language,message,values),
    error:(message)=>errorText(language,message),
    size:(value)=>sizeText(language,value),
    bytes:(value,forceMB)=>byteText(language,value,forceMB)
  }),[language]);
  return <Context.Provider value={value}>{children}</Context.Provider>;
}
export function useI18n():I18n{
  const value=useContext(Context);
  if(!value)throw new Error("LanguageProvider is missing");
  return value;
}
