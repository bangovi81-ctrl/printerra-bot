// Stable domain codes; labels are translated separately.
export const categoryNames = {TEXTILE:"Текстиль",SUBLIMATION:"Сублимация",UNSPECIFIED:"Не указано"} as const;
export type OrderCategory = keyof typeof categoryNames;
export type CategoryChoice = Exclude<OrderCategory,"UNSPECIFIED">;
export const categories: readonly CategoryChoice[] = ["TEXTILE","SUBLIMATION"];
export const catalog = {
  TEXTILE: [
    {code:"CHILDRENS_T_SHIRTS",label:"Детские футболки"},
    {code:"UMBRELLAS",label:"Зонты"},
    {code:"JACKETS",label:"Куртки"},
    {code:"VESTS",label:"Жилеты"},
    {code:"SHOPPER_BAGS",label:"Сумки-шопперы"},
    {code:"BAGS_BACKPACKS",label:"Сумки и рюкзаки"},
    {code:"THERMAL_UNDERWEAR",label:"Термобельё"},
    {code:"APRONS",label:"Фартуки"},
    {code:"SHORTS",label:"Шорты"},
    {code:"TROUSERS",label:"Штаны"},
    {code:"WOMENS_T_SHIRTS",label:"Женские футболки"},
    {code:"MENS_T_SHIRTS",label:"Мужские футболки"},
    {code:"HOODIES",label:"Толстовки"},
    {code:"SWEATSHIRTS",label:"Свитшоты"},
    {code:"CAPS",label:"Кепки"},
  ],
  SUBLIMATION: [
    {code:"BOTTLES",label:"Бутылки"},
    {code:"MUGS",label:"Кружки для сублимации"},
    {code:"PILLOWCASES",label:"Наволочки для подушек"},
    {code:"PENS",label:"Ручки"},
    {code:"THERMAL_MUGS",label:"Термокружки"},
    {code:"THERMOSES",label:"Термосы"},
    {code:"PHOTO_STONES",label:"Фотокамни для сублимации"},
    {code:"PHOTO_CRYSTALS",label:"Фотокристаллы для сублимации"},
    {code:"KEYCHAINS",label:"Брелки для сублимации"},
    {code:"PUZZLES",label:"Пазлы"},
    {code:"MICE_MOUSEPADS",label:"Мышки и коврики для сублимации"},
    {code:"PHOTO_FRAMES",label:"Фоторамки для сублимации"},
    {code:"SUBLIMATION_PAPER",label:"Бумага для сублимации"},
    {code:"PLAQUES",label:"Плакетки"},
    {code:"ALUMINIUM_BOARDS",label:"Алюминиевые доски"},
    {code:"PLATES",label:"Тарелки для сублимации"},
    {code:"CLOCKS",label:"Часы для сублимации"},
  ],
} as const;
export type ProductChoice = (typeof catalog)[CategoryChoice][number]["code"];
export type ProductType = ProductChoice|"UNSPECIFIED";
export const paymentNames = {PAID:"Оплачено",UNPAID:"Не оплачено",UNSPECIFIED:"Не указано"} as const;
export type PaymentStatus = keyof typeof paymentNames;
export type PaymentChoice = Exclude<PaymentStatus,"UNSPECIFIED">;
export const paymentChoices: readonly PaymentChoice[] = ["PAID","UNPAID"];
export type ProductDraft = {category:CategoryChoice|"",productType:ProductChoice|"",productName:string};
export type ProductMetadata = {category:CategoryChoice,productType:ProductChoice,productName:string};
export const emptyProduct = ():ProductDraft => ({category:"",productType:"",productName:""});
export function productDraft(order:{category:OrderCategory,productType:ProductType,productName:string}):ProductDraft {
  return {category:order.category==="TEXTILE"||order.category==="SUBLIMATION"?order.category:"",
    productType:order.productType&&order.productType!=="UNSPECIFIED"?order.productType:"",
    productName:order.productName??""};
}
export function paymentDraft(status:PaymentStatus):PaymentChoice|"" {return status==="PAID"||status==="UNPAID"?status:"";}
export function productLabel(type:ProductType):string {
  return [...catalog.TEXTILE,...catalog.SUBLIMATION].find(x=>x.code===type)?.label??"Не указано";
}
export function productMetadata(draft:ProductDraft):ProductMetadata {
  if(!draft.category||!categories.includes(draft.category))throw Error("Выберите категорию заказа");
  if(!draft.productType||!catalog[draft.category].some(p=>p.code===draft.productType))throw Error("Выберите тип товара, соответствующий категории");
  const name=draft.productName.trim();
  if(!name||[...name].length>255||name.includes("\0"))throw Error("Укажите название товара (до 255 символов)");
  return {category:draft.category,productType:draft.productType,productName:name};
}
