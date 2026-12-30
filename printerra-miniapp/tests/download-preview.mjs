// Build with VITE_ALLOW_TEST_LOGIN=true, then run node tests/download-preview.mjs.
// API and native Telegram bridge are mocked; no actual bot tokens or user data.
import {chromium} from "playwright";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";
import {resolve} from "node:path";
const browser=await chromium.launch({headless:true,args:["--no-sandbox"],...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{})});
const png=Buffer.from("iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAAM0lEQVR4nO3OQQEAMAjEsGNKpma6cD5k8EkNNHX7/Sx2NucAAAAAAAAAAAAAAAAAAABJMpyyAiWXIRW4AAAAAElFTkSuQmCC","base64");
const svg=Buffer.from('<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40"><rect width="40" height="40" fill="green"/></svg>');
const pdf=Buffer.from("%PDF-1.4");
const user={userId:"00000000-0000-4000-8000-000000000001",telegramId:101,firstName:"Test",role:"EXECUTOR",active:true};
const file=(i,name,data)=>({fileId:"00000000-0000-4000-8000-00000000000"+i,fileIndex:i,originalName:name,sizeBytes:data.length,size:{format:"A4",widthMm:210,heightMm:297,displayName:"A4"},downloadUrl:"unused"});
const files=[file(2,"print.PNG",png),file(3,"design.svg",svg),file(4,"document.pdf",pdf)];
const order={orderId:12345,category:"TEXTILE",productType:"MENS_T_SHIRTS",productName:"T-shirt",paymentStatus:"UNPAID",phone:"12345678",pickupPoint:"IZMAIL",description:"DTF",status:"OPEN",uploadMode:"MULTIPLE_IMAGES",fileCount:3,creatorTelegramId:101,executorTelegramId:101,createdAt:"2026-12-29T12:00:00Z",files};
const ticketPath="/api/v1/orders/downloads/"+"x".repeat(43);
async function scenario(kind){
  const context=await browser.newContext({acceptDownloads:true,viewport:{width:kind==="native"||kind==="legacy"?390:1000,height:900}});
  const page=await context.newPage(); const errors=[]; const previews=[];
  page.on("pageerror",e=>errors.push(e.message));
  await context.addInitScript(({kind})=>{
      localStorage.setItem("printerra.language","ru");
    if(kind==="native"||kind==="legacy")window.Telegram={WebApp:{initData:"mock",platform:"android",ready(){},expand(){},isVersionAtLeast:()=>kind==="native",downloadFile(params,cb){window.nativeRequest=params;cb(true)},openLink(url){window.externalUrl=url}}};
    if(kind==="picker")window.showSaveFilePicker=async options=>{
      window.saveOptions=options;window.saved=[];
      return {createWritable:async()=>new WritableStream({write(data){window.saved.push(...data)},close(){window.written=true}})};
    };
    else Object.defineProperty(window,"showSaveFilePicker",{value:undefined,configurable:true});
  },{kind});
  await context.route("**/*",async route=>{
    const request=route.request(),url=new URL(request.url()),path=url.pathname;
    if(url.hostname==="telegram.org")return route.fulfill({status:200,contentType:"application/javascript",body:""});
    if(path==="/api/v1/auth/telegram")return route.fulfill({json:{accessToken:"mock-jwt",expiresIn:900,user}});
    if(path===ticketPath){
      assert.equal(request.headers().authorization,undefined);
      return route.fulfill({body:png,contentType:"application/octet-stream",headers:{"Content-Disposition":'attachment; filename="print.PNG"'}});
    }
    if(path.startsWith("/api/")){
      assert.equal(request.headers().authorization,"Bearer mock-jwt");
      if(path==="/api/v1/orders")return route.fulfill({json:{orders:[order],page:0,totalElements:1,totalPages:1,hasPrevious:false,hasNext:false}});
      if(path.endsWith("/download-ticket"))return route.fulfill({json:{path:ticketPath,expiresInSeconds:300}});
      const index=files.findIndex(f=>path.endsWith(f.fileId));
      if(index!==-1){previews.push(files[index].originalName);return route.fulfill({body:[png,svg,pdf][index],contentType:"application/octet-stream"});}
      return route.fulfill({status:404});
    }
    const relative=path==="/"?"index.html":path.slice(1);
    const type=relative.endsWith(".js")?"application/javascript":relative.endsWith(".css")?"text/css":"text/html";
    return route.fulfill({contentType:type,body:await readFile(resolve("dist",relative))});
  });
  const telegram=kind==="native"||kind==="legacy";
  await page.goto(telegram?"https://printerra.test":"http://localhost:8085");
  if(!telegram){
    await page.getByLabel("Подписанный initData или JSON").fill('{"initData":"mock"}');
    await page.getByRole("button",{name:"Войти с тестовыми данными"}).click();
  }
  await page.getByRole("button",{name:"Открыть заказ 12345"}).click();
  for(const name of ["print.PNG","design.svg"]){
    const img=page.getByAltText(name,{exact:true});
    await page.getByText(name,{exact:true}).scrollIntoViewIfNeeded();
    await img.waitFor();
    await page.waitForFunction(name=>Array.from(document.images).some(img=>img.alt===name&&img.complete&&img.naturalWidth>0),name);
  }
  assert.equal(await page.locator(".image-preview").count(),2);
  assert.ok(!previews.includes("document.pdf"));
  const button=page.getByRole("button",{name:"Скачать print.PNG"});
  if(kind==="picker"){
    await button.click();
    await page.waitForFunction(()=>window.written===true);
    assert.deepEqual(await page.evaluate(()=>window.saveOptions),{suggestedName:"print.PNG"});
    assert.deepEqual(await page.evaluate(()=>window.saved),[...png]);
    await page.getByText("Файл сохранён.",{exact:true}).waitFor();
  }else if(kind==="native"){
    await button.click();
    await page.waitForFunction(()=>Boolean(window.nativeRequest));
    assert.deepEqual(await page.evaluate(()=>window.nativeRequest),{url:"https://printerra.test"+ticketPath,file_name:"print.PNG"});
    await page.getByText("Запрос на скачивание принят Telegram.",{exact:true}).waitFor();
  }else if(kind==="legacy"){
    await button.click();
    await page.getByRole("button",{name:"Сохранить через браузер"}).click();
    await page.waitForFunction(()=>Boolean(window.externalUrl));
    assert.equal(await page.evaluate(()=>window.externalUrl),"https://printerra.test"+ticketPath);
  }else{
    const event=page.waitForEvent("download");
    await button.click();
    const download=await event;
    assert.equal(download.suggestedFilename(),"print.PNG");
    assert.deepEqual(await readFile(await download.path()),png);
  }
  assert.deepEqual(errors,[]);
  console.log("PASS:",kind,"PNG/SVG previews, no PDF preview, download");
  await context.close();
}
try{for(const kind of ["picker","native","legacy","browser"])await scenario(kind);}
finally{await browser.close();}
