// Run npm run build, npx playwright install chromium, node tests/branding-theme.mjs.
// Real browser with mocked Telegram and APIs; no secrets needed.
import {chromium} from "playwright";
import {readFile} from "node:fs/promises";
import assert from "node:assert/strict";
import {resolve} from "node:path";
const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{})});
const user={userId:"00000000-0000-4000-8000-000000000001",telegramId:101,firstName:"Александрос",role:"EXECUTOR",active:true};
const order={orderId:12345,category:"TEXTILE",productType:"MENS_T_SHIRTS",productName:"T-shirt",paymentStatus:"UNPAID",phone:"12345678",pickupPoint:"IZMAIL",description:"DTF",status:"OPEN",uploadMode:"OTHER",fileCount:0,creatorTelegramId:101,executorTelegramId:101,createdAt:"2026-12-29T12:00:00Z",files:[]};
try{
  for(const width of [320,1000]){
    const context=await browser.newContext({viewport:{width,height:820}});
    await context.addInitScript(()=>{
      localStorage.setItem("printerra.language","ru");
      const events=new Map();
      window.Telegram={WebApp:{initData:"mock",platform:"tdesktop",colorScheme:"dark",ready(){},expand(){},
        onEvent(name,fn){events.set(name,fn)},offEvent(name){events.delete(name)},
        setHeaderColor(value){window.headerColor=value},setBackgroundColor(value){window.backgroundColor=value}}};
      window.changeTelegramTheme=value=>{
        window.Telegram.WebApp.colorScheme=value;events.get("themeChanged")?.();
      };
    });
    await context.route("**/*",async route=>{
      const url=new URL(route.request().url());
      const path=url.pathname;
      if(url.hostname==="telegram.org")return route.fulfill({contentType:"application/javascript",body:""});
      if(path==="/api/v1/auth/telegram")return route.fulfill({json:{accessToken:"mock",expiresIn:900,user}});
      if(path==="/api/v1/orders"){
        const filter=url.searchParams.get("status");
        const orders=filter==="ALL"||filter==="OPEN"?[order]:[];
        return route.fulfill({json:{orders,page:Number(url.searchParams.get("page")??0),totalElements:orders.length,totalPages:1,hasPrevious:false,hasNext:false}});
      }
      if(path==="/api/v1/orders/12345")return route.fulfill({json:order});
      if(path.startsWith("/api/"))return route.fulfill({status:404,body:"Not found"});
      const relative=path==="/"?"index.html":path.slice(1);
      const mime=relative.endsWith(".js")?"application/javascript":relative.endsWith(".css")?"text/css":relative.endsWith(".webp")?"image/webp":"text/html";
      return route.fulfill({contentType:mime,body:await readFile(resolve("dist",relative))});
    });
    const page=await context.newPage();
    const errors=[];
    page.on("pageerror",error=>errors.push(error.message));
    await page.goto("https://printerra.test");
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    const theme=page.getByRole("switch",{name:"Тёмная тема"});
    assert.equal(await page.locator("html").getAttribute("data-theme"),"dark");
    assert.equal(await theme.getAttribute("aria-checked"),"true");
    await page.waitForFunction(()=>document.querySelector(".brand-image")?.naturalWidth>0);
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
    // Before an explicit preference, follow Telegram's changes.
    await page.evaluate(()=>window.changeTelegramTheme("light"));
    await page.waitForFunction(()=>document.documentElement.dataset.theme==="light");
    await theme.click();
    await page.waitForFunction(()=>document.documentElement.dataset.theme==="dark");
    // Manual choice is stored and is not overwritten by themeChanged.
    await page.evaluate(()=>window.changeTelegramTheme("light"));
    assert.equal(await page.locator("html").getAttribute("data-theme"),"dark");
    assert.equal(await page.evaluate(()=>localStorage.getItem("printerra.theme")),"dark");
    await theme.click();
    await page.waitForFunction(()=>document.documentElement.dataset.theme==="light");
    await page.reload();
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    assert.equal(await page.locator("html").getAttribute("data-theme"),"light");
    assert.equal(await page.evaluate(()=>window.headerColor),"#ffffff");
    // Home returns from filters and from detail to the unfiltered list.
    await page.getByRole("button",{name:"Закрытые",exact:true}).click();
    await page.getByText("Заказов нет").waitFor();
    await page.getByRole("button",{name:"В главное меню",exact:true}).click();
    await page.getByRole("button",{name:"Открыть заказ 12345"}).click();
    await page.getByRole("button",{name:"Изменить",exact:true}).click();
    await page.getByLabel("Описание").fill("Проверка");
    page.once("dialog",dialog=>dialog.dismiss());
    await page.getByRole("button",{name:"В главное меню",exact:true}).click();
    assert.equal(await page.getByLabel("Описание").inputValue(),"Проверка");
    page.once("dialog",dialog=>dialog.accept());
    await page.getByRole("button",{name:"В главное меню",exact:true}).click();
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    await page.getByRole("button",{name:/Новый заказ/}).click();
    await page.getByLabel("ID заказа").fill("54321");
    page.once("dialog",dialog=>dialog.dismiss());
    await page.getByRole("button",{name:"В главное меню",exact:true}).click();
    assert.equal(await page.getByLabel("ID заказа").inputValue(),"54321");
    page.once("dialog",dialog=>dialog.accept());
    await page.getByRole("button",{name:"В главное меню",exact:true}).click();
    await page.getByRole("heading",{name:"Заказы",exact:true}).waitFor();
    assert.deepEqual(errors,[]);
    console.log("PASS:",width,"px: logo, navigation, unsaved changes, theme switch and persistence");
    await context.close();
  }
}finally{await browser.close();}
