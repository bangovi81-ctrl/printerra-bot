import {useEffect,useRef,useState} from "react";
import {imageMime,previewImage} from "../api/fileHandling";
import type {OrderFile} from "../api/types";
import {useI18n} from "../i18n/LanguageProvider";

export default function ImagePreview({token,orderId,file}:{token:string;orderId:number;file:OrderFile}) {
  const {t}=useI18n();
  const root=useRef<HTMLDivElement>(null);
  const [visible,setVisible]=useState(false);
  const [url,setUrl]=useState("");
  const [failed,setFailed]=useState(false);
  const mime=imageMime(file.originalName);
  useEffect(()=>{
    if(!mime || visible)return;
    const element=root.current;
    if(!element)return;
    if(typeof IntersectionObserver==="undefined"){setVisible(true);return;}
    const observer=new IntersectionObserver(entries=>{
      if(entries.some(entry=>entry.isIntersecting)){setVisible(true);observer.disconnect();}
    },{rootMargin:"240px"});
    observer.observe(element);
    return ()=>observer.disconnect();
  },[mime,visible]);
  useEffect(()=>{
    if(!mime||!visible)return;
    const controller=new AbortController();
    let objectUrl="";
    setUrl("");setFailed(false);
    previewImage(token,orderId,file,controller.signal).then(blob=>{
      if(controller.signal.aborted)return;
      objectUrl=URL.createObjectURL(blob);setUrl(objectUrl);
    }).catch(()=>{if(!controller.signal.aborted)setFailed(true);});
    return ()=>{
      controller.abort();
      if(objectUrl)URL.revokeObjectURL(objectUrl);
    };
  },[token,orderId,file.fileId,file.originalName,mime,visible]);
  if(!mime)return null;
  return <div className="image-preview" ref={root}>
    {failed?<p className="muted">{t("Предпросмотр недоступен для этого файла. Скачайте оригинал.")}</p>:
      url?<img src={url} alt={file.originalName} onError={()=>setFailed(true)} decoding="async"/>:
      <p className="muted">{t("Загрузка изображения…")}</p>}
  </div>;
}
