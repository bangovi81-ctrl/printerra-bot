import type {Format,Mode,MugPosition,OrderFile,Size} from "./types";
import type {ProductDraft} from "./productCatalog";

export const textileFormats:readonly Format[]=["A3","A4","A5","A6","CUSTOM"];
export const mugPositions={OPPOSITE_HANDLE:"Напротив ручки",BEHIND_HANDLE:"За ручкой",IN_FRONT_OF_HANDLE:"Перед ручкой"} as const;
export type MugChoice=keyof typeof mugPositions;
export type PrintDraft={format:Format|"",width:string,height:string,position:MugChoice|"",comment:string};
export type ProductSelection=Pick<ProductDraft,"category"|"productType">;
export const emptyPrint=():PrintDraft=>({format:"",width:"",height:"",position:"",comment:""});
export const isMug=(type:ProductSelection["productType"])=>type==="MUGS"||type==="THERMAL_MUGS";
export const actualPosition=(value:unknown):value is MugChoice=>typeof value==="string"&&Object.hasOwn(mugPositions,value);
export function rulesChanged(a:ProductSelection,b:ProductSelection){
  return a.category!==b.category||isMug(a.productType)!==isMug(b.productType);
}
export function changePrint<T extends PrintDraft>(draft:T,a:ProductSelection,b:ProductSelection):T {
  if(a.category!==b.category)return {...draft,format:"",width:"",height:"",position:""};
  if(isMug(a.productType)!==isMug(b.productType))return {...draft,position:""};
  return draft;
}
export function printDraft(file:OrderFile):PrintDraft{
  const s=file.size;
  return {format:textileFormats.includes(s.format as Format)?s.format as Format:"",
    width:s.format==="CUSTOM"?String(s.widthMm??""):"",
    height:s.format==="CUSTOM"||s.format==="HEIGHT_MM"?String(s.heightMm??""):"",
    position:actualPosition(file.mugPosition)?file.mugPosition:"",
    comment:file.comment??""};
}
const mm=(value:string)=>/^\d+$/.test(value)&&Number(value)>=1&&Number(value)<=1_000_000;
export function printRequest(draft:PrintDraft,product:ProductSelection,mode:Mode):Size{
  const comment=draft.comment.trim();
  if([...comment].length>1000||comment.includes("\0"))throw Error("Комментарий к файлу — до 1000 символов");
  if(product.category==="SUBLIMATION"){
    if(!mm(draft.height))throw Error("Укажите высоту изображения в мм");
    const mug=isMug(product.productType);
    if(mug&&!actualPosition(draft.position))throw Error("Выберите позицию изображения на кружке");
    return {format:"HEIGHT_MM",heightMm:Number(draft.height),mugPosition:mug?draft.position as MugPosition:"NOT_APPLICABLE",comment};
  }
  if(product.category!=="TEXTILE")throw Error("Выберите категорию заказа");
  if(mode==="OTHER")return {format:"NOT_APPLICABLE",mugPosition:"NOT_APPLICABLE",comment};
  if(!draft.format||!textileFormats.includes(draft.format))throw Error("Выберите формат текстиля или свой размер");
  if(draft.format==="CUSTOM"){
    if(!mm(draft.width)||!mm(draft.height))throw Error("Укажите корректный размер для каждого файла.");
    return {format:"CUSTOM",widthMm:Number(draft.width),heightMm:Number(draft.height),mugPosition:"NOT_APPLICABLE",comment};
  }
  return {format:draft.format,mugPosition:"NOT_APPLICABLE",comment};
}
