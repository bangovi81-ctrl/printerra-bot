// Run with Vite dev server on 127.0.0.1:5173. All API responses are mocked.
import { chromium } from "playwright";
import assert from "node:assert/strict";
const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{})});
const page=await browser.newPage({viewport:{width:390,height:844},deviceScaleFactor:1,isMobile:true,hasTouch:true,acceptDownloads:true});
await page.addInitScript(()=>localStorage.setItem("printerra.language","ru"));
await page.addInitScript(()=>Object.defineProperty(window,"showSaveFilePicker",{value:undefined,configurable:true}));
const ticketPath="/api/v1/orders/downloads/"+"x".repeat(43);
const errors=[];
page.on("pageerror",e=>errors.push(e.message));
const user={userId:"00000000-0000-4000-8000-000000000001",telegramId:123456789,firstName:"Тест",lastName:null,username:"test",role:"EXECUTOR",active:true};
const file={fileId:"00000000-0000-4000-8000-000000000002",fileIndex:0,originalName:"print.png",sizeBytes:200000,size:{format:"A4",widthMm:210,heightMm:297,displayName:"A4"},downloadUrl:"/api/v1/orders/54321/files/00000000-0000-4000-8000-000000000002"};
const makeOrder=(id)=>({orderId:id,category:"TEXTILE",productType:"MENS_T_SHIRTS",productName:"T-shirt",paymentStatus:"UNPAID",phone:"+37300000000",pickupPoint:"IZMAIL",description:"Тестовая печать на футболке",status:"OPEN",uploadMode:"SINGLE_IMAGE",fileCount:1,creatorTelegramId:user.telegramId,executorTelegramId:user.telegramId,createdAt:"2026-12-28T10:00:00Z",updatedAt:"2026-12-28T10:00:00Z",files:[file]});
let orders=[makeOrder(54321)]; let createdMultipart="";let loginCount=0; let listQueries=[];
await page.route("https://telegram.org/**",route=>route.fulfill({status:200,contentType:"application/javascript",body:""}));
await page.route("**/api/v1/**",async route=>{
  const request=route.request(); const url=new URL(request.url());const method=request.method();
  const send=(json,status=200)=>route.fulfill({status,json});
  if(url.pathname==="/api/v1/auth/telegram"){
     loginCount++;assert.equal(request.postDataJSON().initData,"mock-data");return send({accessToken:"mock-jwt",tokenType:"Bearer",expiresIn:900,user});
  }
  if(url.pathname===ticketPath)return route.fulfill({status:200,body:"mock file",contentType:"application/octet-stream",headers:{"Content-Disposition":'attachment; filename="print.png"'}});
  assert.equal(request.headers().authorization,"Bearer mock-jwt");
  if(url.pathname==="/api/v1/orders"&&method==="GET"){
    const status=url.searchParams.get("status");const index=Number(url.searchParams.get("page"));listQueries.push({status,index});const filtered=orders.filter(o=>status==="ALL"||o.status===status);
    return send({orders:filtered.slice(index*10,index*10+10),page:index,size:10,totalElements:filtered.length,totalPages:Math.ceil(filtered.length/10),hasPrevious:index>0,hasNext:(index+1)*10<filtered.length});
  }
  if(url.pathname==="/api/v1/orders"&&method==="POST"){
    createdMultipart=request.postData()||"";
    assert.match(request.headers()["content-type"],/multipart\/form-data/);
    assert.match(createdMultipart,/name="metadata"/);
    assert.match(createdMultipart,/Content-Type: application\/json/i);
    assert.match(createdMultipart,/"orderId":12345/);
    assert.match(createdMultipart,/"uploadMode":"MULTIPLE_IMAGES"/);
    assert.match(createdMultipart,/"format":"HEIGHT_MM","heightMm":85,"mugPosition":"OPPOSITE_HANDLE","comment":"First art"/);
    assert.match(createdMultipart,/"format":"HEIGHT_MM","heightMm":75,"mugPosition":"BEHIND_HANDLE","comment":"Second art"/);
    assert.equal((createdMultipart.match(/name="files"/g)||[]).length,2);
    assert.match(createdMultipart,/"category":"SUBLIMATION"/);
    assert.match(createdMultipart,/"productType":"MUGS"/);
    assert.match(createdMultipart,/"productName":"White mug"/);
    assert.match(createdMultipart,/"paymentStatus":"PAID"/);
    const next={...makeOrder(12345),uploadMode:"MULTIPLE_IMAGES",fileCount:2,category:"SUBLIMATION",productType:"MUGS",productName:"White mug",paymentStatus:"PAID",files:[
      {...file,originalName:"first.png",size:{format:"HEIGHT_MM",widthMm:null,heightMm:85,displayName:"85 mm"},mugPosition:"OPPOSITE_HANDLE",comment:"First art"},
      {...file,fileId:"00000000-0000-4000-8000-000000000003",fileIndex:1,originalName:"second.psd",size:{format:"HEIGHT_MM",widthMm:null,heightMm:75,displayName:"75 mm"},mugPosition:"BEHIND_HANDLE",comment:"Second art"}]};orders.push(next);return send(next,201);
  }
  const match=url.pathname.match(/^\/api\/v1\/orders\/(\d+)(.*)$/);
  if(!match)return send({detail:"Not found"},404);
  const o=orders.find(o=>o.orderId===Number(match[1]));if(!o)return send({detail:"Заказ не найден"},404);
  if(method==="POST"&&match[2].endsWith("/download-ticket"))return send({path:ticketPath,expiresInSeconds:300});
  if(method==="GET"&&match[2].startsWith("/files/"))return route.fulfill({status:200,body:"mock file",contentType:"application/octet-stream"});
  if(method==="GET")return send(o);
  if(method==="PATCH"){Object.assign(o,request.postDataJSON());return send(o);}
  if(method==="DELETE"){orders=orders.filter(x=>x!==o);return route.fulfill({status:204,body:""});}
  return send({detail:"Unsupported"},400);
});
const waitText=async text=>page.getByText(text,{exact:true}).first().waitFor({state:"visible"});
try{
  await page.goto("http://127.0.0.1:5173");
  await waitText("Локальное тестирование");
  await page.getByLabel("Подписанный initData или JSON").fill('{"initData":"mock-data"}');
  await page.getByRole("button",{name:"Войти с тестовыми данными"}).click();
  await page.getByRole("button",{name:"Открыть заказ 54321"}).waitFor();
  assert.equal(loginCount,1);
  assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth),false);
  if(process.env.SCREENSHOT_DIR) await page.screenshot({path:process.env.SCREENSHOT_DIR+"/list.png",fullPage:true});
  await page.getByRole("button",{name:"Закрытые",exact:true}).click();
  await waitText("Заказов нет");
  assert.ok(listQueries.some(q=>q.status==="CLOSED"));
  await page.getByRole("button",{name:"Все",exact:true}).click();
  await page.getByRole("button",{name:"Открыть заказ 54321"}).click();
  await page.getByRole("button",{name:"В процессе",exact:true}).click();
  await page.getByRole("button",{name:"Закрыт",exact:true}).click();
  await waitText("Изменения сохранены");
  await page.getByRole("button",{name:"Изменить",exact:true}).click();
  await page.getByLabel("Описание").fill("Исправленный заказ");
  await page.getByLabel("Статус оплаты").selectOption("PAID");
  await page.getByRole("button",{name:"Сохранить",exact:true}).click();
  await waitText("Исправленный заказ");
  await waitText("Оплачено");
  assert.equal(orders[0].paymentStatus,"PAID");assert.equal(orders[0].status,"CLOSED");
  const downloadPromise=page.waitForEvent("download");
  await page.getByRole("button",{name:"Скачать print.png"}).click();await downloadPromise;
  if(process.env.SCREENSHOT_DIR){await page.evaluate(()=>scrollTo(0,0));await page.screenshot({path:process.env.SCREENSHOT_DIR+"/detail.png"});}
  await page.getByRole("navigation").getByRole("button",{name:"Создать",exact:true}).click();
  await page.getByLabel("ID заказа").fill("12345");
  await page.getByRole("radio",{name:/Несколько изображений/}).check();
  await page.getByRole("button",{name:"Продолжить"}).click();
  await page.getByRole("button",{name:"Продолжить"}).click();
  await waitText("Выберите категорию заказа");
  await page.getByLabel("Категория",{exact:true}).selectOption("TEXTILE");
  await page.getByLabel("Тип текстиля",{exact:true}).selectOption("CAPS");
  await page.getByLabel("Товар",{exact:true}).fill("Cap");
  await page.getByRole("button",{name:"Продолжить"}).click();
  await page.locator('input[type=file]').nth(0).setInputFiles({name:"first.png",mimeType:"image/png",buffer:Buffer.from("test1")});
  await page.getByRole("button",{name:"A4",exact:true}).nth(0).click();
  await page.getByLabel("Комментарий к изображению").nth(0).fill("First art");
  await page.getByRole("button",{name:"Назад",exact:true}).click();
  await page.getByLabel("Категория",{exact:true}).selectOption("SUBLIMATION");
  const sublimation=page.getByLabel("Тип сублимации",{exact:true});
  assert.equal(await sublimation.locator("option").count(),18);
  await sublimation.selectOption("MUGS");
  await page.getByLabel("Товар",{exact:true}).fill("White mug");
  await page.getByRole("button",{name:"Română",exact:true}).click();
  assert.equal(await page.getByLabel("Produs",{exact:true}).inputValue(),"White mug");
  await page.getByRole("button",{name:"Русский",exact:true}).click();
  await page.getByRole("button",{name:"Продолжить"}).click();
  assert.equal(await page.getByRole("button",{name:"A4",exact:true}).count(),0);
  assert.equal(await page.getByLabel("Комментарий к изображению").nth(0).inputValue(),"First art");
  await page.locator('input[type=file]').nth(1).setInputFiles({name:"second.psd",mimeType:"application/octet-stream",buffer:Buffer.from("test2")});
  await page.getByRole("button",{name:"Продолжить"}).click();
  await waitText("Укажите высоту изображения в мм");
  await page.getByLabel("Высота изображения, мм").nth(0).fill("85");
  await page.getByLabel("Высота изображения, мм").nth(1).fill("75");
  await page.getByRole("button",{name:"Продолжить"}).click();
  await waitText("Выберите позицию изображения на кружке");
  await page.getByRole("button",{name:"Напротив ручки",exact:true}).nth(0).click();
  await page.getByRole("button",{name:"За ручкой",exact:true}).nth(1).click();
  await page.getByLabel("Комментарий к изображению").nth(1).fill("Second art");
  await page.getByRole("button",{name:"Продолжить"}).click();
  await page.getByLabel("Номер телефона").fill("+37300000000");await page.getByLabel("Описание").fill("Новый тест");
  await page.getByRole("button",{name:"Продолжить"}).click();
  await page.getByRole("alert").filter({hasText:"Выберите статус оплаты"}).waitFor();
  await page.getByLabel("Статус оплаты").selectOption("PAID");
  await page.getByRole("button",{name:"Продолжить"}).click();
  await page.getByRole("button",{name:"Создать заказ",exact:true}).click();
  await page.getByRole("heading",{name:"Заказ № 12345"}).waitFor();
  assert.ok(createdMultipart);
  await page.getByText("First art",{exact:false}).first().waitFor();
  await page.getByText("Second art",{exact:false}).first().waitFor();
  await page.getByRole("navigation").getByRole("button",{name:"Найти",exact:true}).click();
  await page.getByLabel("ID заказа").fill("12345");
  await page.locator("main").getByRole("button",{name:"Найти",exact:true}).click();
  await page.getByRole("heading",{name:"Заказ № 12345"}).waitFor();
  await page.getByRole("button",{name:"Удалить заказ",exact:true}).click();
  await page.getByRole("button",{name:"Удалить",exact:true}).click();
  await waitText("Заказ удалён");assert.ok(!orders.some(o=>o.orderId===12345));
  assert.equal(errors.length,0,errors.join("\n"));
  console.log("PASS: login, list/filter, status, edit, download, multi-file multipart, category switch, sublimation height, positioning and comment, search, delete, mobile width.");
}finally{await browser.close();}
