import {categories,catalog,categoryNames,type ProductDraft,type CategoryChoice,type ProductChoice} from "../api/productCatalog";
import {useI18n} from "../i18n/LanguageProvider";

export default function ProductFields({value,onChange,disabled=false}:{value:ProductDraft;onChange:(value:ProductDraft)=>void;disabled?:boolean}){
  const {t}=useI18n();
  return <div className="stack product-fields">
    <label>{t("Категория")}<select value={value.category} disabled={disabled} onChange={e=>{
      const category=e.target.value as CategoryChoice|"";
      onChange({...value,category,productType:""});
    }}>
      <option value="" disabled>{t("Выберите категорию")}</option>
      {categories.map(c=><option key={c} value={c}>{t(categoryNames[c])}</option>)}
    </select></label>
    {value.category&&<label>{t(value.category==="TEXTILE"?"Тип текстиля":"Тип сублимации")}<select value={value.productType} disabled={disabled}
      onChange={e=>onChange({...value,productType:e.target.value as ProductChoice|""})}>
      <option value="" disabled>{t("Выберите тип товара")}</option>
      {catalog[value.category].map(p=><option key={p.code} value={p.code}>{t(p.label)}</option>)}
    </select></label>}
    {value.productType&&<label>{t("Товар")}<input maxLength={255} value={value.productName} disabled={disabled}
      placeholder={t("Название товара")} onChange={e=>onChange({...value,productName:e.target.value})}/></label>}
  </div>;
}
