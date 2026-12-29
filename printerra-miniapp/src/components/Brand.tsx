import logo from "../assets/printerra-logo.webp";

export default function Brand({onHome,disabled=false}:{onHome?:()=>void;disabled?:boolean}){
  const image=<img className="brand-image" src={logo} alt="PRINTERRA Printer Solution" width={1774} height={887}/>;
  return onHome
    ? <button type="button" className="brand brand-home" aria-label="В главное меню" title="В главное меню" onClick={onHome} disabled={disabled}>{image}</button>
    : <div className="brand brand-login">{image}</div>;
}
