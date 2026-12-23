const f=48;const S=`
precision highp float;
uniform vec2 uRes; uniform vec2 uC; uniform float uR0; uniform float uT; uniform float uRot;
uniform float uCos[${f+1}]; uniform float uSin[${f+1}];
uniform float uW, uWob, uGap, uStripe, uHi, uGlow, uWarm, uSat, uDark, uLvl, uSpin, uFlow, uSpread, uVar;
const float TAU = 6.2831853;
float shapeR(float a) {
  float r = uCos[0];
  for (int k = 1; k <= ${f}; k++) { float fk = float(k); r += uCos[k] * cos(fk * a) + uSin[k] * sin(fk * a); }
  return r;
}
vec3 hue(float h) { return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0); }
vec3 disp(float s) {   // s < 0 cool side, s > 0 warm side, 0 = the light itself
  float h = s > 0.0 ? 0.15 - s * 0.16 : 0.5 - s * 0.14;
  return hue(fract(h));
}
void main() {
  vec2 p = vec2(gl_FragCoord.x, uRes.y - gl_FragCoord.y);
  vec2 q = (p - uC) / uR0;
  float r = length(q);
  float th = atan(q.y, q.x);            // screen angle, grows clockwise (y down)
  float a = th - uRot;                  // angle on the shape
  float t = uT;
  // the loop wobbles and drifts a little, like a twisted wire seen in 3D
  float wob = uWob * (0.55 * sin(2.0 * a + t * 0.8 * uFlow) + 0.35 * sin(3.0 * a - t * 1.13 * uFlow + 1.3)
            + 0.2 * sin(5.0 * a + t * 1.7 * uFlow + 2.1));   // no centre drift: the ring stays on the head
  float ringR = shapeR(a) + uGap + wob;
  float phA = t * TAU / 5.0 * uSpin - 2.4;   // same as ph1 below: the ring is thicker where it's lit
  float dA = atan(sin(th - phA), cos(th - phA)), dB = atan(sin(th - phA - 3.14159), cos(th - phA - 3.14159));
  float litW = exp(-dA * dA / 0.5) + 0.7 * exp(-dB * dB / 0.5);
  float w = uW / uR0 * (1.0 + uVar * sin(2.0 * a + t * 0.9 * uFlow + 0.5)) * (1.0 + 0.6 * uVar * litW) * (1.0 + 0.25 * uLvl);   // even width; uVar = how much it may vary
  float d = r - ringR;
  float u = d / w;
  float aa = 1.2 / (uR0 * w);
  float band = sqrt(clamp(1.0 - u * u, 0.0, 1.0)) * (1.0 - smoothstep(1.0 - aa, 1.0 + aa, abs(u)));   // soft, rounded profile
  // Two specular lights travel clockwise (roughly opposite each other). Each one is white in the
  // middle and splits into colour on both sides (red/orange one way, blue the other), like light
  // dispersed by a glass ring. Away from them the ring is mostly dark with a faint iridescence.
  float ph1 = t * TAU / 5.0 * uSpin - 2.4;
  float ph2 = ph1 + 3.14159 + 0.5 * sin(t * 0.7 * uFlow);
  float e1 = 0.75 + 0.25 * sin(t * TAU / 5.0 * uSpin + 0.3);
  float e2 = 0.55 + 0.4 * sin(t * TAU / 5.0 * uSpin + 2.6);
  float d1 = atan(sin(th - ph1), cos(th - ph1));
  float d2 = atan(sin(th - ph2), cos(th - ph2));
  float sg = 0.25 + 0.6 * uSpread;                       // how far the colour runs from each light
  float L1 = exp(-d1 * d1 / (sg * sg)) * e1, L2 = exp(-d2 * d2 / (sg * sg)) * e2;
  float W1 = exp(-d1 * d1 / (0.05 + 0.06 * sg)) * e1, W2 = exp(-d2 * d2 / (0.05 + 0.06 * sg)) * e2;   // white cores
  // hue runs with the angle away from each light; thin stripes across the band shift it a little
  // dispersion: warm (yellow → orange → red → magenta) on one side of each light, cool
  // (cyan → blue → violet) on the other; thin stripes across the band nudge the hue
  float s1 = clamp(d1 / sg, -1.6, 1.6) + u * uStripe * 0.08, s2 = clamp(-d2 / sg, -1.6, 1.6) + u * uStripe * 0.08;
  vec3 c1 = disp(s1), c2 = disp(s2);
  c1 = clamp(mix(vec3(dot(c1, vec3(0.333))), c1, uSat), 0.0, 1.0);
  c2 = clamp(mix(vec3(dot(c2, vec3(0.333))), c2, uSat), 0.0, 1.0);
  // faint iridescence everywhere else
  float sb = u * uStripe * 0.5 + a * (5.0 / TAU) + t * 0.08 * uSpin;
  vec3 base = 0.5 + 0.5 * cos(TAU * (sb + vec3(0.0, 0.33, 0.67))); base.g *= 0.8;
  float dark = smoothstep(0.25, 0.95, 0.5 + 0.5 * sin(a * 2.0 - t * 0.7 * uFlow + 1.0));
  vec3 col = base * (1.0 - uDark) * (0.6 + 0.4 * (1.0 - dark)) * band;
  col += (c1 * L1 + c2 * L2) * 2.0 * band * (1.0 + 0.6 * uLvl);
  col += vec3(1.0, 0.98, 0.94) * (W1 + W2) * uHi * band * 1.6;
  // glow: warm halo around the lights, white bloom at their cores
  float reach = 0.03 + 0.3 * uGlow * (1.0 + 0.5 * uLvl);
  float g = exp(-abs(d) / reach);
  float gw = exp(-abs(d) / (reach * 0.5));
  vec3 warm = mix(vec3(1.0), vec3(1.0, 0.5, 0.2), uWarm);
  col += warm * g * (L1 + L2) * 0.35 * uGlow + vec3(1.0) * gw * (W1 + W2) * 0.9 * uHi * uGlow;
  col = min(col, 1.0);
  gl_FragColor = vec4(col, max(max(col.r, col.g), col.b));
}`;const A="attribute vec2 p; void main(){ gl_Position = vec4(p, 0.0, 1.0); }";function R(){const h=new Array(f+1).fill(0),s=new Array(f+1).fill(0);h[0]=1;return{cos:h,sin:s,r0:1,cx:0,cy:0}}function y(h){let s=0,t=0;for(const[o,n]of h){s+=o;t+=n}s/=h.length;t/=h.length;const r=h.map(([o,n])=>[Math.atan2(n-t,o-s),Math.hypot(o-s,n-t)]).sort((o,n)=>o[0]-n[0]);const i=512,a=new Float64Array(i);for(let o=0;o<i;o++){const n=-Math.PI+o/i*2*Math.PI;let p=r.findIndex(b=>b[0]>=n);if(p<0)p=0;const m=r[p],l=r[(p-1+r.length)%r.length];let c=l[0],g=m[0];if(g<c)g+=2*Math.PI;let w=n;if(w<c)w+=2*Math.PI;const v=g>c?(w-c)/(g-c):0;a[o]=l[1]+(m[1]-l[1])*Math.min(1,Math.max(0,v))}const u=[],e=[];for(let o=0;o<=f;o++){let n=0,p=0;for(let l=0;l<i;l++){const c=-Math.PI+l/i*2*Math.PI;n+=a[l]*Math.cos(o*c);p+=a[l]*Math.sin(o*c)}const m=o?Math.sin(Math.PI*o/(f+1))/(Math.PI*o/(f+1)):1;u.push((o?2:1)*n/i*m);e.push((o?2:1)*p/i*m)}const d=u[0];return{cos:u.map(o=>o/d),sin:e.map(o=>o/d),r0:d,cx:s,cy:t}}class k{constructor(s){this.canvas=s;const t=this.gl=s.getContext("webgl",{premultipliedAlpha:true,antialias:false,alpha:true});if(!t){this.ok=false;return}const r=(e,d)=>{const o=t.createShader(e);t.shaderSource(o,d);t.compileShader(o);if(!t.getShaderParameter(o,t.COMPILE_STATUS))throw new Error(t.getShaderInfoLog(o));return o};const i=this.pr=t.createProgram();t.attachShader(i,r(t.VERTEX_SHADER,A));t.attachShader(i,r(t.FRAGMENT_SHADER,S));t.linkProgram(i);t.useProgram(i);const a=t.createBuffer();t.bindBuffer(t.ARRAY_BUFFER,a);t.bufferData(t.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),t.STATIC_DRAW);const u=t.getAttribLocation(i,"p");t.enableVertexAttribArray(u);t.vertexAttribPointer(u,2,t.FLOAT,false,0,0);this.u={};for(const e of["uRes","uC","uR0","uT","uRot","uCos","uSin","uW","uWob","uGap","uStripe","uHi","uGlow","uWarm","uSat","uDark","uLvl","uSpin","uFlow","uSpread","uVar"])this.u[e]=t.getUniformLocation(i,e);this.ok=true;this.shape=R();this._shapeDirty=true}setShape(s){this.shape=s;this._shapeDirty=true}draw(s,t,r,i){if(!this.ok)return;const a=this.gl,u=this.canvas;a.viewport(0,0,u.width,u.height);const e=this.u;if(this._shapeDirty){a.uniform1fv(e.uCos,this.shape.cos);a.uniform1fv(e.uSin,this.shape.sin);this._shapeDirty=false}a.uniform2f(e.uRes,u.width,u.height);a.uniform2f(e.uC,t.cx*i,t.cy*i);a.uniform1f(e.uR0,t.r0*i);a.uniform1f(e.uT,s);a.uniform1f(e.uRot,t.rot||0);a.uniform1f(e.uW,r.width*i);a.uniform1f(e.uWob,r.wobble);a.uniform1f(e.uGap,r.gap);a.uniform1f(e.uStripe,r.stripe);a.uniform1f(e.uHi,r.hi);a.uniform1f(e.uGlow,r.glow);a.uniform1f(e.uWarm,r.warm);a.uniform1f(e.uSat,r.sat);a.uniform1f(e.uDark,r.dark);a.uniform1f(e.uLvl,r.lvl||0);a.uniform1f(e.uSpin,r.spin);a.uniform1f(e.uFlow,r.flow);a.uniform1f(e.uSpread,r.spread??.6);a.uniform1f(e.uVar,r.vary??.12);a.clearColor(0,0,0,0);a.clear(a.COLOR_BUFFER_BIT);a.drawArrays(a.TRIANGLE_STRIP,0,4)}}export{k as Ring,R as circleShape,y as shapeFromPoints};
//# sourceMappingURL=liquid-ring.js.map
