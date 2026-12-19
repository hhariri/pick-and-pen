import sys
BG='#241245'
strings=[-40.5,-13.5,13.5,40.5]
dots=[(-40.5,33,'#F7B24A'),(-13.5,0,'#2FA38A'),(13.5,-33,'#2F6AB0')]
def shapes(k,cx,cy):
    L=[]  # (x1,y1,x2,y2,colour,alpha,width)
    for x in strings: L.append((x,-50,x,50,'#FFFFFF',0.6,3))
    for y in (-17,16): L.append((-50.5,y,50.5,y,'#FFFFFF',0.35,3))
    L.append((-50.5,-50,50.5,-50,'#FFFFFF',1.0,6))
    L=[(cx+a*k,cy+b*k,cx+c*k,cy+d*k,col,al,w*k) for a,b,c,d,col,al,w in L]
    D=[(cx+x*k,cy+y*k,12*k,col) for x,y,col in dots]
    return L,D
def svg(size=1024,k=6.0):
    L,D=shapes(k,size/2,size/2)
    o=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {size} {size}"><rect width="{size}" height="{size}" fill="{BG}"/>']
    for x1,y1,x2,y2,c,a,w in L: o.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{c}" stroke-opacity="{a}" stroke-width="{w}" stroke-linecap="square"/>')
    for x,y,r,c in D: o.append(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{c}"/>')
    o.append('</svg>'); return ''.join(o)
def vd(k=0.55):
    L,D=shapes(k,54,54)
    o=['<?xml version="1.0" encoding="utf-8"?>\n<!-- Pick &amp; Pen icon: a chord shape, root gold, third teal, fifth blue. Generated with the iOS icon from the same geometry. -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">']
    for x1,y1,x2,y2,c,a,w in L: o.append(f'    <path android:pathData="M{x1:.2f},{y1:.2f} L{x2:.2f},{y2:.2f}" android:strokeColor="{c}" android:strokeAlpha="{a}" android:strokeWidth="{w:.2f}" android:strokeLineCap="square"/>')
    for x,y,r,c in D: o.append(f'    <path android:pathData="M{x-r:.2f},{y:.2f} a{r:.2f},{r:.2f} 0 1,0 {2*r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2*r:.2f},0" android:fillColor="{c}"/>')
    o.append('</vector>\n'); return '\n'.join(o)
open('icon.svg','w').write(svg())
open('ic_launcher_foreground.xml','w').write(vd())
