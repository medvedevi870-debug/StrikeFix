function l(c,a){const o=[1,3,5].map(t=>parseInt(c.slice(t,t+2),16)/255);const s=(Math.max(...o)+Math.min(...o))/2;const h=a==="gold"?44/60:22/60;const r=a==="gold"?.58:.48;const n=(1-Math.abs(2*s-1))*r;const e=n*(1-Math.abs(h%2-1)),i=s-n/2;return"#"+[n,e,0].map(t=>Math.round((t+i)*255).toString(16).padStart(2,"0")).join("")}export{l as metalTint};
//# sourceMappingURL=metal-tint.js.map
