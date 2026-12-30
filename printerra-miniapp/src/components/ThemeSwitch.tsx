import type {Theme} from "../theme";
import Icon from "./Icon";
import {useI18n} from "../i18n/LanguageProvider";

export default function ThemeSwitch({theme,onToggle}:{theme:Theme;onToggle:()=>void}){
  const {t}=useI18n();
  const dark=theme==="dark";
  return <button type="button" className="theme-switch" role="switch" aria-checked={dark}
    aria-label={t("Тёмная тема")} title={t(dark?"Включить светлую тему":"Включить тёмную тему")} onClick={onToggle}>
    <span className="theme-switch-track" aria-hidden="true">
      <span className="theme-switch-thumb"/>
      <Icon name="sun" className="theme-switch-sun"/>
      <Icon name="moon" className="theme-switch-moon"/>
    </span>
  </button>;
}
