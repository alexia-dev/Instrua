import { useMemo } from "react";
import { qrcodegen } from "./qrcodegen";

export default function KioskCheckIn(){
  const destination=useMemo(()=>window.location.origin+window.location.pathname+"#/app/minha-vez",[]);
  const qr=useMemo(()=>qrcodegen.QrCode.encodeText(destination,qrcodegen.QrCode.Ecc.MEDIUM),[destination]);
  const size=qr.size, quiet=4;
  const cells:string[]=[];
  for(let y=0;y<size;y++)for(let x=0;x<size;x++)if(qr.getModule(x,y))cells.push(`<rect x="${x}" y="${y}" width="1" height="1"/>`);
  const svg=`<svg xmlns="http://www.w3.org/2000/svg" viewBox="-${quiet} -${quiet} ${size+quiet*2} ${size+quiet*2}" role="img" aria-label="Código QR para abrir Minha vez no Instrua"><rect x="-${quiet}" y="-${quiet}" width="${size+quiet*2}" height="${size+quiet*2}" fill="white"/><g fill="#263125">${cells.join("")}</g></svg>`;
  return <main className="instrua-kiosk" id="main-content">
    <header><img src="/brand-icon.svg" alt="" /><span>instrua</span></header>
    <section className="instrua-kiosk-content">
      <p className="kiosk-kicker">AUTOATENDIMENTO</p>
      <h1>Chegou para seu atendimento?</h1>
      <p className="kiosk-intro">Use a câmera do celular para avisar à recepção que você chegou.</p>
      <div className="kiosk-card">
        <div className="kiosk-qr" dangerouslySetInnerHTML={{__html:svg}} />
        <ol>
          <li><strong>Abra a câmera</strong><span>Use a câmera normal do celular.</span></li>
          <li><strong>Aponte para o código</strong><span>Toque no aviso que aparecer na tela.</span></li>
          <li><strong>Entre na sua conta</strong><span>Confirme sua chegada em “Minha vez”.</span></li>
        </ol>
      </div>
      <p className="kiosk-help"><strong>Precisa de ajuda?</strong><br/>Peça apoio à recepção. Você também pode informar seu nome diretamente.</p>
    </section>
    <footer>Este código só abre o Instrua. Ele não mostra seus dados pessoais.</footer>
  </main>;
}
