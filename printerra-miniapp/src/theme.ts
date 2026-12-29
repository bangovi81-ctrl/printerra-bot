import {useEffect,useLayoutEffect,useState} from "react";
import {telegram} from "./telegram";

export type Theme="light"|"dark";
export const THEME_STORAGE_KEY="printerra.theme";
export function readThemePreference(storage: Pick<Storage,"getItem">):Theme|null {
  try{
    const saved=storage.getItem(THEME_STORAGE_KEY);
    return saved==="dark"||saved==="light"?saved:null;
  }catch{return null;}
}
export function resolveTheme(preference:Theme|null,telegramScheme:Theme|undefined,systemDark:boolean):Theme{
  return preference??telegramScheme??(systemDark?"dark":"light");
}
function localPreference():Theme|null{
  try{return readThemePreference(window.localStorage);}catch{return null;}
}
function preferredTheme():Theme {
  return resolveTheme(null,telegram?.initData?telegram.colorScheme:undefined,
    window.matchMedia?.("(prefers-color-scheme: dark)").matches??false);
}
function applyTheme(theme:Theme) {
  document.documentElement.dataset.theme=theme;
  const dark=theme==="dark";
  const background=dark?"#101520":"#f2f4f7";
  document.querySelector('meta[name="theme-color"]')?.setAttribute("content",background);
  if(telegram?.initData){
    // Some older Telegram clients only accept their built-in theme colors.
    try{telegram.setHeaderColor?.(dark?"#1a2231":"#ffffff");}catch{}
    try{telegram.setBackgroundColor?.(background);}catch{}
  }
}

export function useTheme(){
  const [preference,setPreference]=useState<Theme|null>(localPreference);
  const [automatic,setAutomatic]=useState<Theme>(preferredTheme);
  const theme=preference??automatic;

  useLayoutEffect(()=>{applyTheme(theme);},[theme]);
  useEffect(()=>{
    const media=window.matchMedia?.("(prefers-color-scheme: dark)");
    const sync=()=>setAutomatic(preferredTheme());
    media?.addEventListener?.("change",sync);
    if(telegram?.initData)telegram.onEvent?.("themeChanged",sync);
    sync();
    return ()=>{
      media?.removeEventListener?.("change",sync);
      if(telegram?.initData)telegram.offEvent?.("themeChanged",sync);
    };
  },[]);

  function toggleTheme(){
    const next:Theme=theme==="dark"?"light":"dark";
    setPreference(next);
    try{window.localStorage.setItem(THEME_STORAGE_KEY,next);}catch{
      // The current session still retains the selected theme if storage is blocked.
    }
  }
  return {theme,toggleTheme};
}
