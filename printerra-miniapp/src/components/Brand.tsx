import logo from "../assets/printerra-logo.webp";
import {useI18n} from "../i18n/LanguageProvider";

export default function Brand({onHome,disabled=false}:{onHome?:()=>void;disabled?:boolean}){
  const {t}=useI18n();
  const image=<img className="brand-image" src={logo} alt="PRINTERRA Printer Solution" width={1774} height={887}/>;
  return onHome
    ? <button type="button" className="brand brand-home" aria-label={t("В главное меню")} title={t("В главное меню")} onClick={onHome} disabled={disabled}>{image}</button>
    : <div className="brand brand-login">{image}</div>;
}
