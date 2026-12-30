import type {Mode} from "../api/types";
import {isMug,mugPositions,textileFormats,type MugChoice,type PrintDraft,type ProductSelection} from "../api/filePrint";
import {useI18n} from "../i18n/LanguageProvider";

export default function FilePrintFields({value,product,mode,onChange,disabled=false}:{
  value:PrintDraft;product:ProductSelection;mode:Mode;onChange:(patch:Partial<PrintDraft>)=>void;disabled?:boolean}){
  const {t}=useI18n();
  return <div className="stack file-print-fields">
    {product.category==="SUBLIMATION"?<>
      <label>{t("Высота изображения, мм")}<input inputMode="numeric" value={value.height} maxLength={7}
        disabled={disabled} onChange={e=>onChange({height:e.target.value})} placeholder="85"/></label>
      {isMug(product.productType)&&<fieldset>
        <legend>{t("Позиция изображения на кружке")}</legend>
        <small>{t("Держите кружку в правой руке.")}</small>
        {(Object.keys(mugPositions) as MugChoice[]).map(position=><button type="button" key={position}
          className={"choice position-choice "+(value.position===position?"chosen":"")} aria-pressed={value.position===position}
          onClick={()=>onChange({position})} disabled={disabled}>{t(mugPositions[position])}</button>)}
      </fieldset>}
    </>:product.category==="TEXTILE"&&mode!=="OTHER"?<fieldset>
      <legend>{t("Размер печати")}</legend>
      <div className="size-options">{textileFormats.map(format=><button type="button" key={format}
        className={"pill "+(value.format===format?"selected":"")} aria-pressed={value.format===format}
        disabled={disabled} onClick={()=>onChange({format})}>{format==="CUSTOM"?t("Свой"):format}</button>)}</div>
      {value.format==="CUSTOM"&&<div className="two-col">
        <label>{t("Ширина, мм")}<input inputMode="numeric" maxLength={7} value={value.width} disabled={disabled} onChange={e=>onChange({width:e.target.value})} placeholder="210"/></label>
        <label>{t("Длина, мм")}<input inputMode="numeric" maxLength={7} value={value.height} disabled={disabled} onChange={e=>onChange({height:e.target.value})} placeholder="297"/></label>
      </div>}
    </fieldset>:null}
    <label>{t("Комментарий к изображению")} <span className="muted">{t("Необязательно")}</span>
      <textarea rows={2} maxLength={1000} value={value.comment} disabled={disabled} onChange={e=>onChange({comment:e.target.value})}
        placeholder={t("Уточните детали печати для этого файла")}/>
    </label>
  </div>;
}
