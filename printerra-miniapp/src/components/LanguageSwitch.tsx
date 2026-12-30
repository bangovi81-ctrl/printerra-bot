import {useI18n} from "../i18n/LanguageProvider";

export default function LanguageSwitch(){
  const {language,setLanguage,t}=useI18n();
  return <div className="language-switch" role="group" aria-label={t("Язык интерфейса")}>
    <button type="button" lang="ru" title="Русский" aria-label="Русский" aria-pressed={language==="ru"} onClick={()=>setLanguage("ru")}>RU</button>
    <button type="button" lang="ro" title="Română" aria-label="Română" aria-pressed={language==="ro"} onClick={()=>setLanguage("ro")}>RO</button>
  </div>;
}
