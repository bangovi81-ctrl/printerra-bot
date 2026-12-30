// npm run build; npx playwright install chromium; node tests/language-ui.mjs
// Static production build and mock Telegram/APIs; no credentials required.
import {chromium} from "playwright";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";
import {resolve} from "node:path";
const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{})});
const user={userId:"00000000-0000-4000-8000-000000000001",telegramId:101,firstName:"Alex",role:"ADMIN",active:true};
const order={orderId:12345,category:"TEXTILE",productType:"MENS_T_SHIRTS",productName:"T-shirt",paymentStatus:"UNPAID",phone:"+37300000000",pickupPoint:"MUNCESTI",description:"Текст клиента",status:"OPEN",uploadMode:"OTHER",fileCount:0,creatorTelegramId:101,executorTelegramId:101,createdAt:"2026-12-29T12:00:00Z",files:[]};
try{
  for(const width of [320,1000]){
    const ctx=await browser.newContext({viewport:{width,height:850}});
    let loginCount=0,filterCalls=[], adminCalls=0;
    await ctx.addInitScript(()=>{window.Telegram={WebApp:{initData:"mock",colorScheme:"light",ready(){},expand(){}}};});
    await ctx.route("**/*",async route=>{
      const url=new URL(route.request().url()),path=url.pathname;
      if(url.hostname==="telegram.org")return route.fulfill({contentType:"application/javascript",body:""});
      if(path==="/api/v1/auth/telegram"){loginCount++;return route.fulfill({json:{accessToken:"mock",expiresIn:900,user}});}
      if(path==="/api/v1/orders"){
        filterCalls.push(url.searchParams.get("status"));
        return route.fulfill({json:{orders:[order],page:0,totalElements:1,totalPages:1,hasPrevious:false,hasNext:false}});
      }
      if(path==="/api/v1/orders/12345")return route.fulfill({json:order});
      if(path.startsWith("/api/v1/auth/admin")){
        adminCalls++;
        return route.fulfill({json:{defaultExecutorId:null,users:[{telegramId:"101",role:"ADMIN",firstName:"Alex",registered:true,profileActive:true}]}});
      }
      if(path.startsWith("/api/"))return route.fulfill({status:404});
      const relative=path==="/"? "index.html":path.slice(1);
      const type=relative.endsWith(".js")?"application/javascript":relative.endsWith(".css")?"text/css":relative.endsWith(".webp")?"image/webp":"text/html";
      return route.fulfill({contentType:type,body:await readFile(resolve("dist",relative))});
    });
    const page=await ctx.newPage(), errors=[];
    page.on("pageerror",e=>errors.push(e.message));
    await page.goto("https://printerra.test");
    const ru=page.getByRole("button",{name:"Русский",exact:true});
    const ro=page.getByRole("button",{name:"Română",exact:true});
    await page.getByRole("heading",{name:"Comenzi",exact:true}).waitFor();
    await page.getByText("Deschisă",{exact:true}).waitFor();
    assert.equal(await ro.getAttribute("aria-pressed"),"true");
    assert.equal(await page.locator("html").getAttribute("lang"),"ro");
    assert.equal(await page.getByText("Текст клиента",{exact:true}).count(),1);
    await page.getByRole("button",{name:"Deschise",exact:true}).click();
    await page.waitForFunction(()=>document.querySelector(".order-card"));
    assert.equal(filterCalls.at(-1),"OPEN");
    const requests=filterCalls.length;
    await ru.click();
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    await page.getByText("Открыт",{exact:true}).waitFor();
    assert.equal(loginCount,1);
    assert.equal(filterCalls.length,requests);
    await page.getByRole("switch",{name:"Тёмная тема"}).click();
    await page.waitForFunction(()=>document.documentElement.dataset.theme==="dark");
    await page.getByRole("button",{name:/Новый заказ/}).click();
    const field=page.getByLabel("ID заказа");
    await field.fill("12");
    await page.getByRole("button",{name:"Продолжить"}).click();
    await page.getByText("ID заказа должен состоять из пяти цифр.").waitFor();
    await ro.click();
    assert.equal(await page.getByLabel("ID comandă").inputValue(),"12");
    await page.getByText("ID-ul comenzii trebuie să conțină cinci cifre.").waitFor();
    assert.equal(await page.locator("html").getAttribute("data-theme"),"dark");
    page.once("dialog",dialog=>dialog.accept());
    await page.getByRole("button",{name:"La meniul principal"}).click();
    await page.getByRole("button",{name:/Panou de administrare/}).click();
    await page.getByRole("heading",{name:"Panou de administrare"}).waitFor();
    await page.getByText("Neatribuit",{exact:true}).waitFor();
    await page.getByLabel("Rolul utilizatorului nou").selectOption("EXECUTOR");
    const calls=adminCalls;
    await ru.click();
    assert.equal(await page.getByLabel("Роль нового пользователя").inputValue(),"EXECUTOR");
    assert.equal(adminCalls,calls);
    assert.equal(await page.evaluate(()=>localStorage.getItem("printerra.language")),"ru");
    await page.reload();
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    assert.equal(await ru.getAttribute("aria-pressed"),"true");
    assert.equal(await page.locator("html").getAttribute("lang"),"ru");
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
    assert.deepEqual(errors,[]);
    await ctx.close();
  }
  console.log("Language UI checks passed");
}finally{await browser.close()}
