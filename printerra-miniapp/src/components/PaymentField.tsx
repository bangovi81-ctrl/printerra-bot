import {paymentChoices,paymentNames,type PaymentChoice,type PaymentStatus} from "../api/productCatalog";
import {useI18n} from "../i18n/LanguageProvider";

export function PaymentBadge({status}:{status:PaymentStatus}){
  const {t}=useI18n();
  const value=status==="PAID"||status==="UNPAID"?status:"UNSPECIFIED";
  return <span className={"badge payment-badge payment-"+value.toLowerCase()}><span className="dot"/>{t(paymentNames[value])}</span>;
}

export default function PaymentField({value,onChange,disabled=false}:{value:PaymentChoice|"";onChange:(value:PaymentChoice|"")=>void;disabled?:boolean}){
  const {t}=useI18n();
  return <label>{t("Статус оплаты")}<select value={value} disabled={disabled} onChange={e=>onChange(e.target.value as PaymentChoice|"")}>
    <option value="" disabled>{t("Выберите статус оплаты")}</option>
    {paymentChoices.map(p=><option key={p} value={p}>{t(paymentNames[p])}</option>)}
  </select></label>;
}
