package com.spyderrex.collider.gl

object Shaders {
    private const val H = "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n"
    /** Everything solid: the detector, the tunnel, the hall. uO is where it stands, seen from the camera. */
    const val MESH_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in vec3 n; layout(location=2) in vec4 c; uniform mat4 uP; uniform mat3 uR; uniform vec3 uO; uniform float uS; uniform vec3 uK; out vec3 vN,vV,vC,vL;
void main(){ vec3 q=p*uS*uK; vL=q; vec3 w=uR*q+uO; vV=w; vN=uR*n; vC=c.rgb*c.rgb; gl_Position=uP*vec4(w,1.); }
"""
    const val MESH_FS = H + """
in vec3 vN,vV,vC,vL; out vec4 o; uniform int uMode; uniform float uA,uLamp,uFog,uGlow; uniform vec3 uFogC,uSun,uUp,uTint;
void main(){ vec3 V=-normalize(vV); vec3 N=normalize(vN); if(dot(N,V)<0.)N=-N; float d=length(vV);
  if(uMode==1){ float f=1.-abs(dot(N,V)); vec3 c=sqrt(vC)*uTint; o=vec4(c*(.008+.13*f*f*f)*uA,0.); return; }
  float lum=max(max(vC.r,vC.g),vC.b); bool lit=vC.r>.98&&vC.g>.98&&vC.b>.98; if(lit){ o=vec4(mix(uFogC,vec3(1.,.985,.94),exp(-d*uFog*.5)),uA); return; }
  vec3 L=uSun; float k=1.; float up=dot(N,uUp);
  if(uLamp>0.){ float z=mod(vL.z+1.,uLamp)-6.1; vec3 l=vec3(-.85,1.45,0.)-vec3(vL.x,vL.y,z); float r=max(length(vec3(l.xy,max(abs(z)-.6,0.))),.35); k=min(2.1,1.9/(r*r*.55+.55)); }
  float df=max(dot(N,L),0.); vec3 R=reflect(-V,N); float sp=pow(max(dot(R,L),0.),28.)*.35+pow(max(dot(R,uUp),0.),12.)*.12; vec3 rim=vec3(.10,.13,.17)*pow(1.-max(dot(N,V),0.),3.);
  vec3 c=vC*(vec3(.20,.22,.26)*(1.+.45*up)+vec3(1.,.95,.87)*df*1.05+vec3(.30,.36,.44)*max(dot(N,V),0.)*.55); c+=(sp*vec3(1.,.97,.92)*.5+rim)*(.25+lum); c*=uLamp>0.?k*1.05+.10:1.; c+=uGlow*vec3(.9,.25,.1)*.3;
  c=c/(1.+c*.35); c=mix(uFogC,pow(c,vec3(.4545)),exp(-d*uFog)); o=vec4(c*uA,uA); }
"""
    /** Flat pieces built by the game: silicon, chambers, and blocks of energy. t is when they light up. */
    const val BOX_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in vec3 n; layout(location=2) in vec3 c; layout(location=3) in float t; uniform mat4 uP; uniform vec3 uO; out vec3 vN,vV,vC; out float vT;
void main(){ vec3 w=p+uO; vV=w; vN=n; vC=c; vT=t; gl_Position=uP*vec4(w,1.); }
"""
    const val BOX_FS = H + """
in vec3 vN,vV,vC; in float vT; out vec4 o; uniform float uT,uA; uniform int uMode; uniform vec3 uSun;
void main(){ if(vT>uT)discard; vec3 V=-normalize(vV),N=normalize(vN); if(dot(N,V)<0.)N=-N; float f=1.-abs(dot(N,V));
  if(uMode==1){ o=vec4(vC*(.015+.08*f*f)*uA,0.); return; }
  float fl=exp(-(uT-vT)*.35)*.9; vec3 c=vC*(.32+.55*max(dot(N,uSun),0.)+.30*max(dot(N,V),0.))+pow(max(dot(reflect(-V,N),uSun),0.),20.)*.18; c+=vC*fl; if(uMode==2){ o=vec4(c*uA*(.10+.5*f*f*f),uA*.05); return; } o=vec4(c*uA,uA); }
"""
    /** Lines with some thickness and a glow. */
    const val RIB_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in vec3 d; layout(location=2) in vec2 s; layout(location=3) in vec4 c; uniform mat4 uP; uniform vec3 uO; uniform vec2 uPx; uniform float uW; out float vS,vT; out vec4 vC;
void main(){ vec3 w=p+uO; vec4 a=uP*vec4(w,1.); float e=max(.0005,length(w)*.002); vec4 b=uP*vec4(w+d*e,1.); vec2 q=(b.xy/max(b.w,1e-5)-a.xy/max(a.w,1e-5))*uPx; float l=length(q); vec2 n=l>1e-6?vec2(-q.y,q.x)/l:vec2(0.,1.); float wd=abs(s.x)*uW; a.xy+=n*sign(s.x)*wd/uPx*a.w; vS=sign(s.x); vT=s.y; vC=c; gl_Position=a; }
"""
    const val RIB_FS = H + """
in float vS,vT; in vec4 vC; out vec4 o; uniform float uT,uHead,uA,uOver;
void main(){ if(vT>uT)discard; float x=abs(vS); float core=smoothstep(.42,.18,x); float halo=exp(-x*x*5.)*(1.-x); float h=uHead*exp(-(uT-vT)*1.1); vec3 c=vC.rgb*(core*.85+halo*.34)+vec3(1.)*core*h*.9+vC.rgb*halo*h*1.6; o=vec4(c*vC.a*uA,uOver*clamp(core+halo*.6,0.,1.)*vC.a*uA); }
"""
    const val DOT_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in float s; layout(location=2) in vec4 c; uniform mat4 uP; uniform vec3 uO; uniform float uPx,uMin; out vec4 vC;
void main(){ vec4 a=uP*vec4(p+uO,1.); gl_Position=a; gl_PointSize=clamp(s*uPx/max(a.w,1e-5),uMin,220.); vC=c; }
"""
    const val DOT_FS = H + """
in vec4 vC; out vec4 o; void main(){ vec2 q=gl_PointCoord*2.-1.; float r=dot(q,q); if(r>1.)discard; float k=exp(-r*4.)-.018; o=vec4((vC.rgb*k+vec3(1.)*exp(-r*22.)*.7)*vC.a,0.); }
"""
    const val LAND_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in vec2 n; uniform mat4 uP; uniform vec3 uO; uniform vec4 uB; out vec2 vU; out vec3 vN,vV; out float vH;
void main(){ vec3 w=p+uO; vV=w; vU=vec2((p.x-uB.x)/(uB.z-uB.x),(uB.w-p.y)/(uB.w-uB.y)); vN=vec3(n,sqrt(max(0.,1.-dot(n,n)))); vH=p.z; gl_Position=uP*vec4(w,1.); }
"""
    const val LAND_FS = H + """
in vec2 vU; in vec3 vN,vV; in float vH; out vec4 o; uniform sampler2D uT; uniform vec3 uSun,uSky; uniform float uDim; uniform vec2 uC; uniform float uNear;
void main(){ vec3 c=texture(uT,vU).rgb; c*=c; vec3 N=normalize(vN); float d=length(vV); bool under=dot(N,normalize(vV))>.0; float water=smoothstep(.05,.02,c.r)*step(vH,374.5); float l=max(dot(N,uSun),0.)*1.25+.30; c*=l; vec3 R=reflect(normalize(vV),vec3(0.,0.,1.)); c+=water*(vec3(.10,.15,.20)*pow(1.-abs(normalize(vV).z),2.)*1.6+pow(max(dot(R,uSun),0.),90.)*vec3(1.,.9,.7)*.6);
  if(under)c=vec3(.03,.026,.022)+c*.05; c*=uDim; c=pow(c,vec3(.4545)); float f=1.-exp(-d*.0000135); c=mix(c,uSky,f*.85); vec2 e=min(vU,1.-vU); float edge=smoothstep(0.,.10,min(e.x,e.y)); o=vec4(mix(uSky,c,edge),1.); }
"""
    const val SKY_VS = H + "layout(location=0) in vec2 a; out vec2 v; void main(){ v=a; gl_Position=vec4(a,.9999,1.); }"
    const val SKY_FS = H + "in vec2 v; out vec4 o; uniform vec3 uF,uX,uY,uA,uB; void main(){ float h=normalize(uF+uX*v.x+uY*v.y).z; o=vec4(mix(uA,uB,smoothstep(-.02,.55,h)),1.); }"
    const val PIC_FS = H + "in vec2 v; out vec4 o; uniform sampler2D uT; void main(){ o=vec4(texture(uT,v*.5+.5).rgb,0.); }"
    /** Inside the pipe, a little behind the protons. Millimeters. */
    const val PIPE_VS = H + """
layout(location=0) in vec3 p; layout(location=1) in float a; uniform mat4 uP; uniform float uBend; uniform vec2 uE; out vec3 vQ; out float vA;
void main(){ vec3 q=p; vQ=vec3(p.xy,-p.z); vA=a; q.x+=uBend*p.z*p.z; gl_Position=uP*vec4(q-vec3(uE,0.),1.); }
"""
    const val PIPE_FS = H + """
in vec3 vQ; in float vA; out vec4 o; uniform float uTr,uHot; uniform vec3 uL; uniform float uBr;
float h(vec2 p){ return fract(sin(dot(p,vec2(41.3,289.1)))*43758.5); }
void main(){ float z=vQ.z+uTr; vec3 c=vec3(.62,.34,.20); float ln=floor(vA*8.); float s=abs(fract(vA*8.)-.5); float sl=step(s,.035)*step(.35,fract(z/11.+h(vec2(ln,floor(z/11.)))*.3)); c*=1.-.93*sl; c*=.93+.07*h(vec2(floor(vA*260.),floor(z*.05))); float ring=smoothstep(.985,.995,fract(z/420.)); c=mix(c,vec3(.75,.77,.8),ring);
  vec3 d=uL-vec3(vQ.xy,vQ.z); float r2=dot(d,d); float k=uBr*1750./(r2+300.); float amb=.045+.05*exp(-vQ.z*.0030); c=c*(amb+k); float dw=length(uL.xy-vQ.xy); float near=exp(-dw*dw*.018)*exp(-abs(uL.z-vQ.z)*.02); c+=vec3(1.,.25,.08)*near*uHot*1.3; c*=exp(-vQ.z*.0009)*(.25+.75*smoothstep(15.,95.,vQ.z)); o=vec4(pow(c/(1.+c*.6),vec3(.4545)),1.); }
"""
}
