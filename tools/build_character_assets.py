"""Export TAMO's editable 80 x 112 layered pixel art as native XML vectors.

python tools/build_character_assets.py [--check]
Restores the original character base layers, author-created custom hair layers,
procedural haircuts, and clothing layers for TAMO. Each palette and pixel
cluster can be edited independently.
"""
import base64
from pathlib import Path
from collections import defaultdict
import sys
import xml.etree.ElementTree as ET
import zlib

ROOT=Path(__file__).resolve().parents[1]
DEST=ROOT/'shared/src/commonMain/composeResources/drawable'
WIDTH,HEIGHT=80,112
ANDROID='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ANDROID)


def blank():
    return [[None]*WIDTH for _ in range(HEIGHT)]


def box(grid,x,y,w,h,color):
    for yy in range(max(0,y),min(HEIGHT,y+h)):
        for xx in range(max(0,x),min(WIDTH,x+w)):
            grid[yy][xx]=color


def overlay(base,other):
    for y,row in enumerate(other):
        for x,c in enumerate(row):
            if c is not None:
                base[y][x]=c
    return base


def polygon(grid,points,color):
    for y in range(max(0,min(p[1] for p in points)),min(HEIGHT,max(p[1] for p in points))):
        crossings=[]
        for (x1,y1),(x2,y2) in zip(points,points[1:]+points[:1]):
            if min(y1,y2)<=y+.5<max(y1,y2):
                crossings.append(x1+(y+.5-y1)*(x2-x1)/(y2-y1))
        crossings.sort()
        for left,right in zip(crossings[::2],crossings[1::2]):
            for x in range(max(0,int(left+.5)),min(WIDTH,int(right+.5))):
                grid[y][x]=color


def squeeze(grid,amount=1):
    result=blank()
    for y,row in enumerate(grid):
        for x,c in enumerate(row):
            if c:
                nx=x+amount if x<40 else x-amount
                result[y][nx]=c
    return result


def neutral_material(grid):
    """Keep fabric shading while letting the selected color control its hue."""
    for row in grid:
        for x,c in enumerate(row):
            if c:
                channels=[int(c[i:i+2],16) for i in (1,3,5)]
                value=round(sum(a*b for a,b in zip(channels,(83,84,99)))/266)
                row[x]='#'+f'{value:02X}'*3
    return grid


BASE_LAYERS = {
    'hair_crop': (
        '#000000#080808#101010#202020#282828#303030#383838#404040#484848#505050#585858#606060#686868#707070#787878#808080#888888#909090#989898#A0A0A0#A8A8A8#B0B0B0#C0C0C0#E0E0E0#E8E8E8#FFFFFF',
        'c-rlj+j`?5420Wlj08x4!P$e~|3P<T$35)EvD=HiS*GomG{HY&Bm_@S|4f(5u<G{e7TLS6@dhGC(8{4Vxv%ov2W@2Luh2XIQ!`C%n(W<_w3t2}UmyzX-gv9pq&h+sU%`k^1WCk9Dd&{(2D?c$<xy?nM4#Y=l7Sn?Qrdf9TX;ps>(r8*Pcy|@YisWpdjpnSN-cFVFX?hjVn-hKcsNyWN%%l~{in4mfj#>p=bU-N0^T3ieUxQeF!~@XJOI<SrM5j}TYknUbP(UIMBb2hQ14c({BmR<Q`9XP(_g#{t<$uoDiPcHF;5-I#=Emn;L6R3CL*ZB#|DlZLm4%-isv>+k|=TGAyXrk+LEfa>vf9k=Y3vgk%DJd-n!%_F~-mq>v9rVcon#0pD5EVZzdY1?^o=C5JG7PbJ-GX`)f5$l^izB6ho9-R*GJppLcm=0m0}Has>|(@m7_uJRZT@9Kc6e!~LW%X|^QTA7V&xa2B0kaQ55URRqB@If*G>m!ZhAzrXXyg|xQ1sTL$f$RX5Zyj6HQM#EwMNKR`ps(1C*&-;4~#ZYWi%C%xv=S0o0?R!m$c!v9qk(W?w8Ik<JWv7&>6f+6D(yCg2PN<64?(S7&EjKumB3nBH&%3hQTbvj3B<86ukD@bdZF3Gj(#tk8#HwhL=>ZReg7F%Btje-{v_&_^;5Q!HcUpOnr*XIbSY<3JIlL<8$2(ITMQk~A!M0z|V!UkqPgoDmKlX-0t&+q&p4t%WlgCFQW@WYrqvv6l2cXs1i6gdHQVbV8J>VJeU0M%L2lFrNtmem$#bE5rvu7)MFBZc){pA~GiyUpp<?Oj{gZKK?H%92R@J?P(1{=*hKRS;V9(usp_#UriAXzL4;VjR+99*sJ;^>1v$3tPwM;8tdLx`t%HurpVi?qAgN&nE1hWV+htE;Q4tE;Q4tE;Q4tE;Q4tE;Q4>%Z4;F5X9;',
    ),
    'hair_swept': (
        '#101010#181818#202020#282828#303030#383838#404040#484848#505050#585858#606060#686868#707070#787878#808080#888888#909090#989898#A0A0A0#A8A8A8#B0B0B0#B8B8B8#C0C0C0#C8C8C8#D0D0D0#D8D8D8#E0E0E0#E8E8E8#F0F0F0#F8F8F8',
        'c-rlj+is&U6h$+|H}DPLAV4zz|C!x3X{VJYhIFKP@)A;$imo1?vu(Is{v(u<PrB~&!;gK8(7!-_?Ay!f2>Dtj{aJmKQ8Ityx`Q6D@VbvvLa#-WuU)m^TJZZ9eUu5om+w_QWD9=GA)v4Pg)uPtXRW(zo<j6~UWz#SSEfSPHKi0{oagP9x!+cBUA>D%2j-cP^VOwTn6D4rZQZtYS=PmSA0s}jDPbs_hLhb(AHMr;+~5O?^FD-JU-lsY{)Dch-cJ(@5Y1>kh|!~_Qlt$&fAMY@+z2N<Y91xs=+eCVrrj5U&*iP~nOxzzjPQ+?uwx&a;+B`U%~Sr<53C*Cl+qNHbS?&^`##1r9ZuzqPU)6~@P#kFaU3nCp1fA@MWcH;q00yL8Pky|ZCeV)3eI-;ZZujO@0`}w7}JXou9&h?QrD_OLsDF}7_H{w;bWzN*{9v^)21J$w5%zPBV!fcFG4xCLC{7pE;t_wlt~!^bP5<P6{AvNIIBey2(6r+Q(V@vHp8>-;o}@WpM6?MW26*ZYovQYx#;WDndG&`xUbHle~${Kl%<UvSB6n8a91>FWFFMh3UhtC&U<5uPsq&hFg<+uhWos+*2L)C(-{*g2RV2|Ldkv*q#Dz{*E$ENk{L=Bit$b=t%si1qQzN17>z{3SD6T5$dk-{tHz+5Lfl{-ZgjqK5+VpvD}m(k{>Vo$aP2YR?zxYWnDXf4aO&Lc1p*|i2`ux)c0YCQiXM|wwC0mTKPY+Fy^I>Hl~UDwq$~MV{G89&yaNfToTex*=l7%!dr#|1|1Q7t-p7s=ryg7ak7-KQ$}M-s@&-G#-V62!qDAiqAwaAcJ>^r#%E5vEMvCv$%LI{_MR)YHl-YM`z1Z%DuO0a*4bJtiyj>oxm*x}mlrR79e|Y(AG#ZUYqtR$I8jVJy(P%UpjYgyKjCbcnKrH',
    ),
    'hair_female': (
        '#101010#181818#202020#282828#303030#383838#404040#484848#505050#585858#606060#686868#707070#787878#808080#888888#909090#989898#A0A0A0#A8A8A8#B0B0B0#B8B8B8#C0C0C0#C8C8C8#D0D0D0#D8D8D8#E0E0E0#E8E8E8#F0F0F0#FFFFFF',
        'c-rlj3va795QTe-$2J%n@QYW{|Nk@Z8KBu_cSD-$YNeHYM3tn0FXMR}`|a&N6p^^8s%~$7%#(utMdHW2J)BC2uVK>9;v-37ywkJ`IgsIXo+3fhhT&^R&A4X#|3w~2t<`)V)d8FFGKPS>su#*2>94i!urY_|{Wx#n=wGRdkW)%2#5j)Yg>}6w(6sm=Za8QhrTBhyDQ+6419w^0b(!a7_TI;cH%m$=ilXq%?4?iMbtkUiLG$2!2pk{t&;b4$xQe{b83cevq#laVBc?6LE_nXnho%{NFzH$HNL2lh#+{dUUI?DUTflQ1;WGE&^_`H<c{0b9m$#0YAN^F<^+Qf6$JPu(46Uu}7*l>)m3PYN!a(rC7hd1@9jczZZNZDq)+Qs%PvUc~5;?7F3a-;i?ovC^S?l~TSlc=0Y8}FaDz~k%XVD=cDb8z*omKka$t{7*v%}7_u5NOgmlXS6$`jr%K?-9KtkY6yrJ7A7jR^s`7IN0Kl1z)@EFF>{=)^s9oR@8FPBHG_DFvQqo^6eD#%N_Nx_d^r$m_$J@LFTsSJxqbM})?hEsY8nOOn#KD>@{S3w08qB+UQ3OejlL*(RhhL+lE8N$d#h&rO4`e~CPyfucC8FnD=FC&yYhX3Upm`eLW(N7r%sweGP{%g&JUX~$>@9_AvVH{6uhWjf51aU*z6;qj(M)_QmN!b9E%Rh-`puLJF}USS680}PwcdEO7Z>FGKQd799H6Gl4_T_5lW1sj;xI=6y%{p3yH@${*!+3MO4o2$+fa7gL;h!;FRRX0H1vX=bT7WkuE>l)Dp<e~4m8AzP+Vl)`dG~IY%>oVruwv1MFF^{=Bc$bGfbe^>+ZAzc<IcG5j1Gn8>uWC%(;5b2N@$qc5Je=usGwM3<hMpVxZa38i)5|=#>Iu*L)@;1IH8JyCKR7FO<L-P?w=oP3p`Y>KL{4i?*RHm%mF~Zqh~e=w+pfjFg~oDp&Qt2(bsapW=7Ie(@Egupi;aPKY+?_2l6jq?Zs%c<vfB<G|FF2WdE+0qJVy3py=+KI8r~hS9iE?~;5IFQkMH`B5@y*b4d2wYq$higs%sdcRdl*rYLa|<IhH7?68HN9&Vtk&$B6yLGruQM@An*MM*d*_=D9@m@!PoZ$+-wmD|)ZafAk(M>GbF#jvK#!wxiRt%lomGKf@F9<JI`+JieW$)SuxM6%`c~6%`c~6%`c~6%`c~6%`c~{crRefxur3',
    ),
    'hair_ponytail_back': (
        '#080808#181818#202020#282828#303030#383838#404040#484848#505050#585858#606060#686868#707070#787878#808080#888888#909090#989898#A0A0A0#A8A8A8#B0B0B0#B8B8B8#C0C0C0#C8C8C8#D0D0D0#D8D8D8',
        'c-rmN(UOB8429v=Cb57K1Y7C8|AQ`SXS(;{VrP232lxj~#LEQ$000000N@J|HzM77EPIf;^)}XdZYS(h8*bueow^;6#phg>S&6z7Wpughy)GvdTIyEUtkV>NFa>LmTW>4NyT|rktj|Y^M=u2PJG^tM&vkACZb9#f*f?D->yl#Ywc@eY=3dDuw&(T2-i6WJi>hgVe{`(N%GP;IcWvi$at`9f)(spbv~kdTnSabXJ(5$^VK_sT?cYfJ^QFC{NAGi))?1f5q2J|v-uTqFcfH~-3IG5A008js`~vRG32*',
    ),
    'body_male': (
        '#1D1619#1E171A#20191C#786868#807070#807078#A07870#B08880#B0B0B0#B0B8B8#B88078#B8B8B8#B8B8C0#B8C0C8#C07868#C07870#C08078#C08880#C09088#C0C0C0#C87870#C88070#C88078#C88878#C88880#C88888#C89088#C89888#C89890#C8A0A0#C8A8A0#C8A8A8#D08880#D09080#D09088#D09890#D0A098#D0A898#D0A8A0#D0A8A8#D0B8B0#D0B8B8#D0D0C8#D0D0D0#D0E0D8#D0E0E0#D0E0E8#D89080#D89088#D89890#D8A090#D8A098#D8A898#D8A8A0#D8B0A0#D8B0A8#D8D8D8#D8E0E8#D8E8E8#D8E8F0#D8F0E8#E09888#E09890#E0A090#E0A098#E0A0A0#E0A898#E0A8A0#E0B0A0#E0B0A8#E0B0B0#E0B8A8#E0C0B8#E0C0C0#E0C8C0#E0E0E0#E0E8E8#E0F0F8#E7A58E#E8A8A0#E8B0A0#E8B0A8#E8B8A8#E8B8B0#E8C0B0#E8C0B8#E8D0C8#E8D0D0#E8E8E8#E8F0F8#E8FFFF#EEB9A3#F0B8A8#F0B8B0#F0BAA4#F0C0B0#F0C0B8#F0C8B0#F0C8B8#F0C8C0#F0D0C0#F0D0C8#F0D0D0#F0D0D8#F0D8D0#F0D8D8#F0E8E8#F0F8FF#F0FFFF#F8D0C0#F8D8D0#F8D8D8#F8E0D8#F8E0E0#F8E8E0#F8E8E8#F8F0E0#F8F0E8#F8F0F0#F8F0F8#F8F8F0#F8F8F8#F8F8FF#F8FFF8#F8FFFF#FFD0B8#FFF0E0#FFF0E8#FFF0F0#FFF3E7#FFF8F0#FFF8F1#FFF8F8#FFF8FF#FFFFF8#FFFFFF',
        'c-rlkk6YVB7{{AbMa3Ufo$X|@!a(uYW-HeDYuNQHGMx&Af|J$apa^cV(wHoPxYpy%-Jk7UlBQ`#lU&F1uxIw$K5cTzee&M>-o1G*78`1)p@tgje=fPdP8l}{P?j~-v}G9f-;s01|21(Sv%%1Sa#<E3z(v^yfB=3VY@sZ-D0Of>Vm#JviUHa4xh3>u5elY|g|d8SpZ3Ms`u!gPpe*lf2iV6f#MQrqc$yAiL4O{5mJm<Dj-&dBKS_wk<{bMHI58URl8(iAhrjTyCN~89D6X&hk1ob*{Lp3`dO+}7s}r&D-U6RK;AX1+7Er}_=C6L2-Q?@c=<=c|7!TOFk3D@saSP1OIj$=>ntknjWKs>*7ByF&1J-oS)B2j)YLO_J%gb*jbN=2Rx~)>VfepaTV!7rt?C$bp6Co8cj%k=jln|4pCRHQ0C}lXXqw6&2IzJ=ih~FIqWIO{i#{)2))efb1z%O{>HyJw6U>-fX`e|;J^DM8k(U14;%y(J{&oB~+)I8^P%%aeHM4aP9Vp?g2*k>e?$qc|DcbCr^C*!*<wkz22*x2~N-yu95q2&3QS(``Admml?>PHvMm+zI!SH5IZne*`YXacP$4}*D{f)?HyFCv3mWbtHR5sydRd}E(t^jZQf)gOk%w_Hr7P{E&^*^E&Z%Zp`y3qY+fHdb6v^pFWC-&7lF5m~-u%6jiznx4J{T}coX4(duee1Y6jRUH*r537@n;lbMa-VXTEJy3+2jYc|j5xa}Xuq=Oi=OOKG(4rO|F3&$WHWf+t%bkECQpd13`}*EB@7{At7jOs5zD=?BIa+APgLEZP7YGMPj8~XxLc6w@xHvI!F`Z7&&U%wYuVsV^80MMjDJMU<OU+#&JbO{VQ=$cyEN7;;zwBkfqTzt3^J{7;;R4W(-sYy0L>&%sDuZfipaPY5DplPzOPrF$MwXTaETChjT8;+*A9v&MQ(LFB5jh=R+|$2pc`c8HJAoG;1b5t)$7?qT1LJ<&qr7856T5LIN(2~A69PuU2>_$vIPi>k8ygX58yinPFCNW(5qZZ?3-9V@@8o7K1ky&|&gH(%jYQ+EmMWE{`9R*am6gi!&(BBWnL38X^*~<UFjQ52ISNmbnwS*>bCMLqYqm6<z9L29*~LXRnAgG>@QcxScEKHNUxp6>za)jjUNCff!|_QVZ_*xvw)Ko8h49|c?A;!G9LUQ$yjnQ#Lu}vL+TNGqeYLseZ2D`@Md9&+&$@pQz`MQ4HtCGFAI^Kft}xtss<tilzHU3`)#Y<<vU*FeJsZk<Z@<pA2H(HBy&J%*lqOSb7|NY+-s|}?8|{t6>WUQaN$lQ>Abz_vd7cIB&rEncE)=$?(YleSR04RFYVsT_*tP3nJWd=z2<7vV6u^s1+3eh0c2trgERT@_T1MZ5@UG<x^Yc-7oaicu=O`9C1D;0>;tf<$_UFZhyffha=BUH#X?WUrPkKE1=I4QULk;za{sZY!z;X',
    ),
    'body_female': (
        '#1D1619#1E171A#20191C#786868#807070#807078#989890#989898#A07870#A08888#B08880#B0B0B0#B0B8B8#B88078#B88880#B8A098#B8B8B8#B8B8C0#B8C0C8#C07868#C07870#C08078#C08880#C09088#C0C0C0#C87870#C88070#C88078#C88878#C88880#C89088#C89888#C89890#C8A0A0#C8A8A0#C8A8A8#D08880#D09080#D09088#D09890#D0A098#D0A898#D0A8A8#D0B8B0#D0B8B8#D0D0C8#D0D0D0#D0E0D8#D0E0E0#D0E0E8#D89080#D89088#D89888#D89890#D8A090#D8A098#D8A8A0#D8B0A0#D8B0A8#D8D8D8#D8E0E8#D8E8E8#D8E8F0#D8F0E8#E09888#E09890#E0A090#E0A098#E0A0A0#E0A898#E0A8A0#E0B0A0#E0B0A8#E0B8B0#E0C0B8#E0C0C0#E0C8C0#E0E8E8#E0F0F8#E8A8A0#E8B0A0#E8B0A8#E8B8A8#E8B8B0#E8C0B0#E8C0B8#E8C8C0#E8D0C8#E8D0D0#EEB9A3#F0B0A0#F0B8A8#F0B8B0#F0BAA4#F0C0B0#F0C0B8#F0C8B8#F0C8C0#F0C8C8#F0D0C0#F0D0C8#F0D0D0#F0D0D8#F0D8D0#F0D8D8#F0E0D8#F0E8E0#F0E8E8#F0F0E8#F0F0F0#F0F0F8#F0F8F8#F0F8FF#F0FFFF#F8D8D0#F8D8D8#F8E0D8#F8E0E0#F8E8E0#F8E8E8#F8F0E8#F8F0F0#F8F0F8#F8F8F0#F8F8F8#F8F8FF#F8FFF8#F8FFFF#FFF0E8#FFF0F0#FFF3E7#FFF8F0#FFF8F1#FFF8F8#FFF8FF#FFFFF8#FFFFFF',
        'c-rmP33Jm%6aZjr-Ik^Yy(y)M3L&o3(hEw3-J8T%A)zgC5;sY4NnM-9y+eRlsum<idD{Kg-PKKSbVV~^7{AG6>>cUz)2{aEsZbcjC`K`gQH)|pAe1wgD~OOJ<p{FmD%Jcvgt|Ry<mR#L+M5*enn8pxp#YT9TtJo<rj!8t%OgXCR6+<#ju3e8R|b%uN)HG<gNLzBV2DMij&Zj9bjm;oQ#`(<RB5IMUE{tFLLkGh={*SIBc7%b8o)oM^$-e8+4qzip#gmBxpW}A!|s@Vd_~Ox=)rdrIxna45SqUVs|%_dUxKM>svm2s15HclAvYQ;wD+54$5M00#9$g%n_XvMa}(fi_qc={>UKck8^Ycbj01ahodHb?JQTxe2F83Pv1xgW>3_g9SmA#Gb`&<L(I7%PfYE0;=)uW&nD-AM_Y@=EGpQ(wmSs`urxhsPCjzi#S>pIO+>i4NQ!JI7lSA16D=LA<eu}c|oe)Kc-pB|&OK4+SeDj?%P8qrV$@y=7aACfEFPy*dHQUuJd+p>)qCBg_dSG5JiDjum*+p5r7+A#js9SIBgyo7T%Q((ErYMclgmkIGbMUGPq5XyCLX$jHXDa14<avE7ZvI#qHk8jKDO60^-1W-S)8%k6w5pX}Ur}OjXm)^xp<I5Kh7tt$Z*{GAEAWU#%hK<P(oeAI+}r-4l58)j6|T{cY`X=ZUq1PASU^H$n%_D~V$RzqemN#v`qpjT4zMScFg@)91fjY)<gw<YM?p<ro@cT1C?YU<c5?FU)YR0ubMDnr{g2d-58g?6HOk+<&OOAlLmB!3iPbr0c?oq|1Ac2$(3MQ>24BDShPwpBzH9jZdOd6R!p>Xy$uG*hwPG`;&CO+RhS2ahT=$(Lw_nYx&0TIRE-p6ehXadVc-}lh-q2w<4!RKxW#RU`*mb#GZy+^T40C(CUhIXyVrFh=qygi#RA3@51(=NE;1PN2>j|{=^~c{UCY!#5-rkeqeewDG)%Q+EYRAu1t8>+{WZueBtF<^2>0Mr4ZZ)nypUl%W6LzjddNuY|p(w8=@dUvz*`u){2vMFfP&N9RkjS%}3n|(gu$Myf#bln{a7X8Nkza!OiV%;zfHk{+zZB^?uPAE!DM5(w-cmLD&E?ZbPjb9&y!WwbA3Er43&jItqir9gbe~D$@rKX3b1%ZXvB6)`LD`P?KD^s!+}cF9BkX_N2H$TsPQA^#H?8}0toOn8UG{45-Rqsr2(PtNnqZgF|0Ui#S!=SZy>?<{St#x+?EZtGcw?y~vPJvzV*GlXuD2;3TszTfMR={7<EIRu>XkT;i(|4Z*J^?g;S~i*s#K)of{<W)jMe3aJR9R(uGME|l6YKnBg%84P&fk5SEIa49p%AZVdNcw_p=j$w{PG{^B(v0IIuov@<uU=N8*1NN-Vb',
    ),
    'details_male': (
        '#1E1215#1E1315#201216#201316#201416#201417#201517#201518#211417#211517#211518#221414#221518#221519#221617#221619#231618#231619#241517#24171A#291C20#2F1919#301D1C#311D1B#311D1C#321D1C#331F1E#351F1D#351F1F#352020#371F1D#382221#382222#3C2421#3D2422#3F2524#412522#412525#472726#4A2B28#993B2C#A14536#A24738#A44939#A54838#A64938#A64B3A#A74939#A74A39#A84B3A#C88067#C98369#CC866D#CE836A#CE856D#CE866C#CE866D#D57055#D57558#D67A5D#D77459#D7765B#D8785C#D8795C#D97A5E',
        'c-rmJ#}0x(6h`5(AT#19Vi$YC-h0>ge<_!&F~r1pzU99-i+hCt006*O<g&?xY1xjGFZg5BNL$L3Qbq#zQt^zow03M;`lC*3WhiCDbl_gGS*^L1lH2N({c+&68}+W&8}@l1@V9QS$34v6^Kw0N)ens)v&C}0T2Dve^!A(W?kL1b9Jnn2000000DjvWrdSD(',
    ),
    'shirt': (
        '#1C191D#282127#303030#48404A#585858#606060#686868#787878#808080#989898#A0A0A0#A8A8A8#B0B0B0#B8B8B8#C0C0C0#C8C8C8#D0D0D0#D8D8D8#E0E0E0#E8E8E8#F0F0F0#F8F8F8#FFFFFF',
        'c-rlj+irs}3_xo(!rCN++DY^Oe>x{z###^ws`fDXJRxij&dqSS2!bF8f*=TjAP9mW2*N7>V63^d&@`*NP2-ehI0{v|n0(r3z$YKJ##&wJ<7^!~k+JH<r?f#LvbR{{BMRPoLO^`3&)q47?iCdRJbZ?duUYB1KJ?S8N_~+hFOEK+ea%XT9p4Q(1Thv?H$9Qaz6C_oVUC5u3IP^d^5HKXYMMh-?3?l@AFg$n3JbZ$3Loc_Hg@*X$XuASCQD0vF|EcUz22m!HVEG8G>IXvNIc%kz0330sdh_ejQ>(9jF-p9gfm>9M+WVl?>hNxU*dD)21{pt$Jg-~@)_|ZJ{&h#zwcArD|kJ4g^I@e!;X(5t!k&7H~D7W@s@#)#k}vEb7NH(q$6Kt%l{i6p7rU$ZTZsY<CO0@41U!Ha>F5V&Ym4F^qZWXzt0`s?vwu=K@bE%5dII}dpa<#',
    ),
    'pants': (
        '#151515#1A1A1A#2D2D2D#2F2F2F#323232#343434#353535#373737#3A3A3A#3C3C3C#3F3F3F#424242#444444#474747#4F4F4F#585460#606060#686868#6D6D6D#707070#727272#7A7A7A#7D7D7D#828282#858585#8D8D8D#959595#989898#A5A5A5#A8A8A8#AAAAAA#ABABAB#ADADAD#B0B0B0#B2B2B2#B5B5B5#B8B4C0#D0C8D0#E2E2E2#E5E5E5#E8E8E8#EBEBEB#EEEEEE#F0F0F0#F6F6F6#F9F9F9#FFFFFF',
        'c-rli+it=z3_#hS!A=9)N`V1$+N6vPcFF($-JBG5dD)ac?ZKyM6h-Qh?KtXaBnW~a2!bF8f*=TjAP9mW2!bF8e-lEu{e=)ReW#zkLmJ<F&zZib5Y~@h9MbqCgj1&P7{YQz)HtTG_P~R9<s3QMY(sd-_pR2{y5w{2K-ML9WOE<FG1K=BrX@NH8Y<0vyGv`&FX`D^t`EVrmym4qJ?xzKE<UcCO<yy8TB*IiBv@AlbyfL`&m-teUkU1Bb8TIfntiO=yClVOp4-qGytC)is4ESS;`2UL5Hb6LC>4FpIbV%XE#hhPH5lYep*0PUx<Y_D=IeXmP#^UfFDk9f@-B9x@BDC|?KAFfiYXVgjP9<BCp^H%=iA!8fPN0;XjEWo=Pu4L#Ak{63rC3D9tbTLGc_P(w_nUR`p8;K)+C?eb-Hk^)7kM|O;izyGiaP~{S4okVyu(`(Btdec1HdT6Pn@r0cubRb=p$70qT;YfCLLM`k>$~Q^Iso7z6T46#gL}q&Yi9',
    ),
    'shoes': (
        '#1F1F1F#2D2D2D#2F2F2F#323232#343434#353535#373737#3A3A3A#3C3C3C#3F3F3F#424242#444444#474747#4F4F4F#525252#575757#626262#646464#676767#696969#6A6A6A#6C6C6C#6F6F6F#717171#727272#747474#767676#797979#7B7B7B#7E7E7E#818181#868686#898989#8E8E8E#939393#969696#989898#9B9B9B#9D9D9D#9E9E9E#A0A0A0#A3A3A3#A5A5A5#A6A6A6#A8A8A8#AAAAAA#ABABAB#ACACAC#ADADAD#BABABA#C2C2C2#C7C7C7#CACACA#CDCDCD#CECECE#CFCFCF#D0D0D0#D2D2D2#D8D8D8#E3E3E3#FFFFFF',
        'c-rmKOH+d|7=_`ez?XonHnnM$hI-**6024%R;vI1Zy8{maamlrI?sXy3@<PT#sB~S0000000000000000D2-O64c>B@R%{8z@JKDicW$gp`!t@uTgaWy5E0TYwUx~SLb}>pK!cf-Q}AnyQ#NzvoXo|@SaHQ%WhXY+sd;sCI0=wEW5q2ZvEIa+c#Gb9p2+)ZCRMUrn9rQ$AdK03*U3jm1S`q#shjmVXCS!&Y41|S_;ls80e)=*UlQ_udQ<$(Cc;xe~v<gk^f#HL_1DDlHcg`FTJpxm&o7Sh4`;04cOyCsrh26q@2pBQgZhG$=K!9Tq!l{OeRv!pa0{({RXZ58h8',
    ),
}


def decode_layer(name):
    pal_s,blob=BASE_LAYERS[name]
    pal=['']+[pal_s[i:i+7] for i in range(0,len(pal_s),7)]
    raw=zlib.decompress(base64.b85decode(blob))
    return [[pal[b] or None for b in raw[y*WIDTH:(y+1)*WIDTH]] for y in range(HEIGHT)]


layers={}
for sex in ('male','female'):
    layers['character_body_'+sex]=decode_layer('body_'+sex)
    details=decode_layer('details_male')
    brows=blank()
    for y in range(35):
        brows[y]=details[y].copy()
        details[y]=[None]*WIDTH
    layers['character_face_'+sex]=details
    # Keep the original outer eye bands without corner pupil highlights.
    whites,eyes,glints=blank(),blank(),blank()
    for x in (27,47): box(whites,x,35,7,9,'#FFF5E4')
    pupil_width=5 if sex=='female' else 4
    for x in ((29,47) if sex=='female' else (30,47)):
        box(eyes,x,35,pupil_width,9,'#FFFFFF')
    layers['character_brows_'+sex]=brows
    layers['character_eyes_white_'+sex]=whites
    layers['character_eyes_'+sex]=eyes
    layers['character_eye_highlights_'+sex]=glints
    for style in ('tee','sweatshirt','hoodie','tank','zip_vest'):
        garment=decode_layer('shirt')
        if style in ('sweatshirt','hoodie'):
            for x in (18,55):
                polygon(garment,[(x+2,65),(x+8,65),(x+9,87),(x+7,89),(x,89),(x-1,85)],'#282127')
                polygon(garment,[(x+2,67),(x+6,67),(x+7,85),(x+6,87),(x+1,87),(x+1,82)],'#D8D8D8')
                box(garment,x+1,84,5,2,'#A0A0A0');box(garment,x+2,70,1,10,'#F8F8F8')
        if style=='hoodie':
            polygon(garment,[(29,60),(34,56),(36,56),(36,61),(40,65),(45,61),(45,56),(48,56),(52,60),(50,66),(45,69),(36,69),(30,66)],'#30262D')
            polygon(garment,[(31,60),(34,58),(35,62),(40,67),(46,62),(47,58),(50,60),(48,65),(44,67),(36,67),(32,65)],'#B8B8B8')
            polygon(garment,[(33,76),(35,74),(47,74),(49,76),(49,80),(33,80)],'#B0B0B0')
            box(garment,35,75,12,1,'#E0E0E0');box(garment,34,78,1,2,'#888088');box(garment,47,78,1,2,'#888088')
        if style=='sweatshirt':
            box(garment,39,66,2,17,'#302830');box(garment,41,66,1,16,'#F8F8F8')
            box(garment,30,77,6,1,'#888088');box(garment,46,77,6,1,'#888088')
        if style in ('tank','zip_vest'):
            # Expose the upper arms while retaining dark armhole seams.
            for y in range(58,77):
                for x in range(WIDTH):
                    if x<28 or x>53:
                        garment[y][x]=None
            box(garment,27,63,2,13,'#282127');box(garment,52,63,2,13,'#282127')
            box(garment,29,65,2,11,'#A8A8A8');box(garment,50,65,2,11,'#A8A8A8')
        if style=='zip_vest':
            # A short stand collar and straight front zip. Leave the neck
            # opening clear so the collar reads as fabric around the neck.
            garment=blank()
            polygon(garment,[(28,63),(33,61),(35,61),(36,64),(44,64),(45,61),(48,61),(52,63),(54,66),(53,74),(52,81),(53,84),(27,84),(28,80),(26,72),(26,66)],'#383038')
            polygon(garment,[(29,65),(33,63),(35,63),(36,66),(44,66),(46,63),(48,63),(51,65),(52,68),(51,75),(50,81),(51,82),(29,82),(30,79),(28,71),(28,67)],'#D0D0D0')
            polygon(garment,[(28,69),(30,70),(32,76),(32,81),(29,81),(30,77)],'#909090')
            polygon(garment,[(52,69),(50,70),(48,76),(48,81),(51,81),(50,77)],'#909090')
            box(garment,30,65,4,1,'#E8E8E8');box(garment,46,65,4,1,'#B0B0B0')
            box(garment,34,62,2,3,'#A8A8A8');box(garment,44,62,2,3,'#A8A8A8')
            box(garment,39,65,2,17,'#555555');box(garment,41,66,1,15,'#E8E8E8')
            box(garment,29,82,22,1,'#888888')
        if sex=='female':
            garment=squeeze(garment)
        layers[f'character_top_{style}_{sex}']=garment
    for style in ('joggers','shorts','track_pants'):
        pants=decode_layer('pants')
        if style=='shorts':
            for y in range(96,HEIGHT):
                pants[y]=[None]*WIDTH
            box(pants,27,94,11,2,'#38303A');box(pants,44,94,11,2,'#38303A')
        if style=='track_pants':
            pants=blank()
            polygon(pants,[(27,83),(53,83),(55,87),(54,96),(55,102),(44,104),(42,99),(41,92),(39,92),(38,99),(37,104),(26,102),(26,97),(25,87)],'#38343D')
            polygon(pants,[(28,85),(52,85),(53,88),(52,96),(53,101),(45,102),(44,98),(42,91),(38,91),(36,99),(35,102),(28,101),(28,96),(27,88)],'#A8A8A8')
            polygon(pants,[(28,88),(30,88),(30,97),(31,101),(28,101)],'#808080')
            polygon(pants,[(52,88),(50,88),(50,97),(49,101),(52,101)],'#808080')
            box(pants,28,84,24,2,'#686868');box(pants,31,86,18,1,'#C0C0C0')
            box(pants,28,101,8,2,'#686868');box(pants,44,101,9,2,'#686868')
            box(pants,39,86,1,4,'#D0D0D0');box(pants,41,86,1,3,'#D0D0D0')
        if sex=='female':
            pants=squeeze(pants)
        layers[f'character_bottom_{style}_{sex}']=pants

edge='#383838'
shade='#606060'
mid='#888888'
light='#A8A8A8'
shine='#C0C0C0'

def shapes(grid,*polys):
    for color,points in polys:
        polygon(grid,points,color)

def custom_hair(name):
    return decode_layer('hair_'+name)

layers['character_hair_crop']=custom_hair('crop')
layers['character_hair_swept']=custom_hair('swept')
front=custom_hair('female')
for name in ('ponytail','bun','bob','long'):
    layer=[row.copy() for row in front]
    if name=='bun':
        layer=blank()
        for y,row in enumerate(front):
            for x,c in enumerate(row):
                if c:
                    # Lower the swept crown so the bun is visible above it.
                    ny=9+round(y*.55) if y<20 else y
                    layer[ny][x]=c
    if name in ('bob','long'):
        end=59 if name=='bob' else 69
        # Stepped, tapering locks, with broken light clusters instead of straight
        # rectangular strands. Mirror the silhouette, vary the shading.
        for flip in (False,True):
            lock=blank()
            polygon(lock,[(17,29),(24,29),(24,end-13),(25,end-8),(24,end-5),(26,end-3),
                (24,end),(20,end-1),(17,end),(14,end-4),(15,end-11),(14,43),(15,35)],'#383838')
            polygon(lock,[(18,31),(22,31),(22,end-15),(23,end-10),(21,end-6),(23,end-3),
                (18,end-3),(17,end-11),(18,46),(16,40)],'#888888')
            box(lock,18,35,2,6,'#B0B0B0');box(lock,19,45,2,5,'#A8A8A8')
            box(lock,18,end-8,2,3,'#A8A8A8');box(lock,15,end-11,2,5,'#585858')
            for y,row in enumerate(lock):
                for x,c in enumerate(row):
                    if c:
                        layer[y][79-x if flip else x]=c
    layers['character_hair_'+name]=layer
layers['character_hair_ponytail_back']=custom_hair('ponytail_back')
for name in ('bob','long'):
    layer=blank();end=61 if name=='bob' else 71
    polygon(layer,[(22,29),(58,29),(64,36),(66,end-7),(62,end),(19,end),(14,end-7),(16,37)],'#303030')
    polygon(layer,[(23,31),(57,31),(61,38),(63,end-8),(60,end-2),(21,end-2),(17,end-8),(19,38)],'#888888')
    for x in (20,24,56,60):
        box(layer,x,42,2,end-46,'#A8A8A8')
    layers['character_hair_'+name+'_back']=layer
bun=blank()
polygon(bun,[(33,1),(46,1),(50,5),(50,11),(46,15),(34,15),(30,11),(30,5)],'#383838')
polygon(bun,[(35,3),(44,3),(48,6),(48,10),(44,13),(35,13),(32,10),(32,6)],'#989898')
box(bun,35,4,7,2,'#C8C8C8');box(bun,45,7,2,4,'#686868');box(bun,35,11,9,2,'#686868')
layers['character_hair_bun_back']=bun
# Comma hair: a soft, shaded crown with a six-four part and an
# inward-curving front lock. The fringe stays above the eyes and accessories.
comma=custom_hair('swept')
polygon(comma,[(43,21),(45,21),(48,24),(48,27),(46,27),(44,24)],None)
polygon(comma,[(31,15),(38,12),(45,13),(46,16),(43,19),(38,21),
    (35,24),(35,26),(38,27),(41,27),(40,29),(36,30),(32,29),
    (28,27),(26,24),(26,21),(28,18)],'#484848')
polygon(comma,[(31,15),(38,13),(44,14),(44,16),(41,18),(36,20),
    (33,23),(33,26),(36,28),(33,27),(30,26),(28,23),(29,20)],'#909090')
polygon(comma,[(31,16),(37,14),(42,14),(41,16),(36,18),(32,21),
    (30,24),(29,22),(30,19)],'#B0B0B0')
polygon(comma,[(32,16),(36,15),(39,15),(35,17),(32,19),(30,21),
    (30,20)],'#C0C0C0')
polygon(comma,[(29,24),(32,26),(35,28),(39,28),(36,29),(32,28)],'#686868')
polygon(comma,[(48,17),(53,18),(56,21),(58,25),(58,29),(55,30),
    (53,28),(52,25),(49,23),(47,22)],'#383838')
polygon(comma,[(49,19),(52,19),(54,22),(56,25),(56,28),(54,26),
    (53,24),(50,22)],'#989898')
polygon(comma,[(50,19),(52,20),(54,23),(54,25),(52,23)],'#B8B8B8')
layers['character_hair_comma']=comma

buzz=blank()
shapes(buzz,
    (edge,[(13,28),(14,18),(19,10),(27,6),(38,4),(50,6),(60,11),(66,19),(67,30),(63,36),(59,35),(57,27),(51,25),(28,25),(22,28),(20,36),(16,35)]),
    (mid,[(16,25),(18,18),(23,12),(30,9),(39,7),(49,9),(58,13),(63,20),(64,28),(62,32),(60,30),(59,25),(52,22),(28,22),(21,25),(18,32)]),
    (light,[(20,18),(24,13),(31,10),(40,9),(50,11),(56,14),(49,13),(41,12),(32,13),(25,16)]))
for x,y in [(24,18),(29,16),(35,15),(41,15),(47,16),(53,18),(20,23),(58,23)]:
    box(buzz,x,y,3,1,shade)
    box(buzz,x+1,y-2,2,1,light)
layers['character_hair_buzz']=buzz

quiff=blank()
shapes(quiff,
    (edge,[(12,28),(14,17),(19,10),(26,7),(28,3),(37,1),(48,2),(58,7),(64,15),(68,25),(65,36),(61,38),(57,32),(55,24),(48,22),(40,22),(31,26),(24,28),(20,37),(15,36)]),
    (shade,[(16,25),(18,17),(24,12),(29,10),(32,6),(40,4),(49,5),(57,9),(61,16),(64,24),(62,32),(59,29),(57,22),(47,19),(38,20),(28,24),(21,27),(18,32)]),
    (mid,[(20,17),(26,12),(33,10),(36,6),(43,5),(51,7),(56,11),(57,16),(51,17),(43,17),(34,21),(25,24),(20,24)]),
    (light,[(23,16),(29,12),(35,11),(39,7),(46,7),(52,9),(55,12),(49,11),(43,11),(38,15),(31,18),(25,20)]),
    (shine,[(32,12),(38,9),(43,8),(49,9),(45,10),(40,11),(36,14)]),
    (mid,[(57,16),(61,19),(63,25),(62,29),(60,25),(59,21)]),
    (edge,[(23,25),(30,23),(37,20),(45,18),(51,19),(44,20),(38,22),(29,26)]))
layers['character_hair_quiff']=quiff

mohawk=blank()
# The shaved scalp is tinted with the selected skin tone.
scalp=blank()
shapes(mohawk,
    (edge,[(32,19),(28,16),(27,10),(33,5),(32,11),(40,1),(46,1),(41,10),(53,2),(51,11),(57,7),(54,16),(48,20),(44,23),(36,23)]),
    (mid,[(33,17),(30,13),(30,10),(32,8),(32,14),(42,3),(44,2),(39,14),(51,5),(48,15),(54,10),(51,16),(45,20),(38,21)]),
    (light,[(33,14),(40,5),(43,3),(39,11),(36,17)]),
    (light,[(40,17),(49,8),(47,14),(44,18)]),
    (shine,[(37,12),(41,6),(43,4),(40,9)]),
    (shade,[(36,20),(41,15),(46,12),(42,19),(39,21)]),
    (light,[(48,17),(53,12),(51,16),(47,19)]))
layers['character_hair_mohawk']=mohawk
shapes(scalp,
    ('#E5E5E5',[(21,29),(20,24),(22,19),(27,15),(33,12),(40,10),(47,12),(54,15),(59,19),(61,24),(59,29),(56,30),(53,26),(27,26),(24,30),(22,30)]),
    ('#F8F8F8',[(22,25),(23,20),(28,16),(34,13),(40,12),(47,14),(53,17),(57,20),(59,24),(58,27),(55,27),(52,23),(28,23),(25,27)]))
scalp_shape=[row.copy() for row in scalp]
# Keep the face's existing skin shading where the shaved scalp meets the forehead.
for y,row in enumerate(scalp):
    for x,c in enumerate(row):
        face=layers['character_body_male'][y][x]
        if c and face:
            scalp[y][x]='#FFFFFF' if max(int(face[i:i+2],16) for i in (1,3,5))<100 else None
# A little close-cut texture at the temples follows the curve of the scalp.
for x,y in [(24,22),(26,19),(29,17),(26,24),(29,21),(32,19),
            (54,18),(57,21),(55,24),(51,20),(58,24)]:
    for xx in range(x,x+2):
        if scalp[y][xx] and layers['character_body_male'][y][xx] is None:
            scalp[y][xx]='#E5E5E5'
# Match the face's dark pixel outline along the outside of the shaved scalp.
# The combined silhouette keeps the outline off the forehead and joins it to the temples.
body=layers['character_body_male']
def head_pixel(x,y):
    return 0<=x<WIDTH and 0<=y<HEIGHT and (scalp_shape[y][x] is not None or body[y][x] is not None)
for y in range(8,31):
    for x in range(18,64):
        if scalp_shape[y][x] and any(not head_pixel(x+dx,y+dy)
                for dy in range(-2,3) for dx in range(-2,3)):
            scalp[y][x]='#1E171A'
layers['character_hair_mohawk_scalp']=scalp

def parted_crown():
    grid=blank()
    shapes(grid,
        (edge,[(11,29),(13,19),(18,11),(27,5),(36,2),(43,2),(53,5),(62,11),(67,20),(69,30),(65,38),(60,38),(57,30),(51,25),(45,21),(40,17),(35,21),(28,25),(22,31),(20,38),(15,37)]),
        (mid,[(15,27),(17,19),(22,12),(30,7),(37,5),(40,7),(38,14),(33,19),(27,23),(20,29),(18,34)]),
        (mid,[(42,6),(49,6),(58,11),(64,19),(66,27),(63,34),(60,28),(53,23),(47,19),(42,14)]),
        (light,[(18,20),(22,13),(29,9),(36,6),(38,7),(34,11),(28,14),(22,19),(18,24)]),
        (light,[(43,7),(49,8),(56,12),(61,18),(62,22),(58,19),(52,15),(46,12)]),
        (shine,[(23,14),(29,10),(35,8),(32,11),(26,14)]),
        (shade,[(39,5),(42,6),(41,13),(44,18),(41,17),(39,14)]))
    return grid

part_mask=blank()
polygon(part_mask,[(19,28),(24,21),(34,15),(40,12),(46,15),(56,21),(61,28),(57,34),(23,34)],'#FFFFFF')
polygon(part_mask,[(20,28),(26,28),(27,35),(24,38),(21,36)],'#FFFFFF')
polygon(part_mask,[(54,28),(60,28),(59,36),(56,38),(53,35)],'#FFFFFF')
part_scalp=blank()
# The reference face has a dark outline from its original swept fringe.
# Replace only that outline and the tiny temple gaps beneath the new part.
for y,row in enumerate(part_mask):
    for x,c in enumerate(row):
        if c:
            face=layers['character_body_female'][y][x]
            if face is None or max(int(face[i:i+2],16) for i in (1,3,5))<100:
                part_scalp[y][x]='#FFFFFF'
layers['character_hair_part_scalp']=part_scalp

# The curtains expose a narrow V at the part. Cover the reference's old
# fringe with skin only inside that opening, keeping the outer hair edge intact.
curtain_scalp=blank()
for y,row in enumerate(part_mask):
    for x,c in enumerate(row):
        face=layers['character_body_male'][y][x]
        if c and (face is None or max(int(face[i:i+2],16) for i in (1,3,5))<100):
            curtain_scalp[y][x]='#FFFFFF'
layers['character_hair_curtains_scalp']=curtain_scalp

curtains=blank()
shapes(curtains,
    (edge,[(12,29),(13,20),(17,12),(24,6),(32,3),(37,3),(40,6),(43,3),(50,3),(57,6),(64,12),(68,21),(68,30),(65,37),(62,39),(59,35),(57,29),(54,25),(50,22),(45,19),(42,17),(40,14),(37,17),(34,19),(29,22),(25,26),(23,32),(20,38),(17,38),(14,34)]),
    (shade,[(15,28),(16,20),(20,13),(26,8),(33,5),(37,5),(39,8),(40,12),(37,15),(32,18),(27,21),(23,26),(20,33),(18,35),(16,32)]),
    (shade,[(41,8),(44,5),(49,5),(56,8),(62,13),(65,21),(65,29),(63,35),(61,33),(59,27),(55,22),(50,19),(45,16),(41,12)]),
    (mid,[(17,25),(19,18),(23,12),(29,8),(35,6),(38,8),(38,11),(34,14),(29,17),(24,21),(20,27),(18,32)]),
    (mid,[(43,8),(47,6),(52,8),(58,12),(62,18),(64,25),(63,30),(60,25),(56,21),(51,17),(46,14),(42,11)]),
    (light,[(20,19),(24,13),(30,9),(35,8),(37,9),(33,11),(28,14),(24,18),(20,23)]),
    (light,[(44,9),(48,8),(53,10),(58,14),(61,19),(57,16),(52,13),(47,11)]),
    (shine,[(25,13),(30,10),(34,9),(32,11),(28,13)]),
    (mid,[(19,29),(22,23),(27,19),(32,16),(29,19),(24,24),(21,31),(19,34)]),
    (light,[(59,22),(62,26),(63,31),(62,33),(61,29)]),
    (edge,[(38,5),(41,6),(42,10),(41,13),(39,15),(40,11)]))
layers['character_hair_curtains']=curtains

space=parted_crown()
layers['character_hair_space_buns']=space
buns=blank()
for cx in (19,61):
    shapes(buns,
        (edge,[(cx-9,17),(cx-10,10),(cx-7,5),(cx-3,2),(cx+3,2),(cx+8,5),(cx+10,10),(cx+9,16),(cx+5,20),(cx-4,20)]),
        (mid,[(cx-7,15),(cx-8,10),(cx-5,6),(cx-1,4),(cx+4,5),(cx+7,8),(cx+8,12),(cx+5,16),(cx,18),(cx-4,17)]),
        (light,[(cx-6,10),(cx-3,6),(cx+2,5),(cx+5,7),(cx+1,7),(cx-3,10),(cx-5,13)]),
        (shade,[(cx-3,15),(cx+2,14),(cx+5,11),(cx+6,8),(cx+7,12),(cx+4,16),(cx,17)]))
layers['character_hair_space_buns_back']=buns

braids=parted_crown()
for cx,flip in ((19,False),(61,True)):
    # Alternating diagonal sections make the plait readable at preview size.
    shapes(braids,(edge,[(cx-4,27),(cx+4,27),(cx+5,34),(cx+3,40),(cx+5,45),(cx+3,50),(cx+4,55),(cx+2,61),(cx+3,65),(cx,70),(cx-3,65),(cx-2,61),(cx-5,55),(cx-3,50),(cx-5,45),(cx-3,40),(cx-5,35)]))
    for k,y in enumerate(range(32,60,5)):
        direction=(-1 if (k+int(flip))%2 else 1)
        shapes(braids,
            (mid,[(cx-3,y),(cx+2,y-2),(cx+4,y+1),(cx+1,y+4),(cx-3,y+5),(cx-4,y+3)]),
            (light,[(cx-2,y+1),(cx+direction*2,y-1),(cx+2,y+1),(cx-1,y+3)]))
    box(braids,cx-3,60,6,2,shade)
    shapes(braids,(mid,[(cx-2,62),(cx+2,62),(cx+2,65),(cx,68),(cx-2,65)]))
layers['character_hair_twin_braids']=braids

lob=parted_crown()
shapes(lob,
    (edge,[(18,22),(25,22),(34,17),(40,15),(44,18),(50,21),(57,24),(60,28),(57,29),(51,26),(45,24),(40,20),(35,24),(29,28),(22,30)]),
    (mid,[(20,23),(26,23),(34,19),(39,17),(38,20),(33,23),(27,27),(22,28)]),
    (light,[(23,23),(29,22),(35,19),(37,19),(32,23),(26,25)]),
    (mid,[(41,18),(45,20),(51,22),(56,25),(58,27),(52,25),(46,23),(42,21)]))
layers['character_hair_wavy_lob']=lob
lob_back=blank()
shapes(lob_back,
    (edge,[(21,26),(58,26),(64,33),(66,40),(64,46),(68,51),(66,58),(62,61),(55,60),(49,57),(31,57),(24,61),(17,60),(13,56),(15,50),(12,44),(15,36)]),
    (mid,[(20,30),(58,30),(62,36),(63,41),(60,47),(65,52),(63,57),(58,58),(51,54),(29,54),(22,58),(17,56),(18,51),(15,44),(18,37)]))
for cx in (20,59):
    shapes(lob,
        (edge,[(cx-4,28),(cx+4,29),(cx+4,35),(cx+2,40),(cx+4,45),(cx+3,50),(cx+1,55),(cx-4,59),(cx-6,57),(cx-3,52),(cx-5,48),(cx-4,44),(cx-6,39)]),
        (mid,[(cx-2,30),(cx+2,31),(cx+2,36),(cx,40),(cx+2,45),(cx+1,50),(cx-1,54),(cx-4,56),(cx-1,51),(cx-3,47),(cx-2,43),(cx-4,39)]),
        (light,[(cx-2,32),(cx,33),(cx,37),(cx-2,40),(cx-1,43),(cx-3,41),(cx-4,37)]),
        (light,[(cx,45),(cx+1,47),(cx-1,51),(cx-3,53),(cx-2,49)]))
layers['character_hair_wavy_lob_back']=lob_back

# Rounded coils use overlapping highlight clusters inside a continuous silhouette.
curly=blank()
shapes(curly,
    (edge,[(13,28),(13,22),(15,18),(14,15),(17,10),(21,9),(23,5),(29,5),(32,2),(38,3),(42,1),(48,3),(52,3),(56,6),(61,7),(64,12),(67,15),(66,20),(68,24),(66,31),(62,35),(59,34),(57,28),(53,26),(49,25),(44,26),(39,24),(34,26),(28,25),(23,28),(20,35),(16,35)]),
    (shade,[(16,25),(17,19),(18,14),(22,12),(25,8),(30,8),(34,5),(39,6),(43,4),(48,6),(53,6),(57,9),(61,10),(64,15),(64,20),(65,24),(63,30),(61,32),(59,26),(54,23),(49,22),(44,23),(39,21),(34,23),(28,22),(22,25),(19,31),(17,31)]),
    (mid,[(19,21),(21,15),(26,11),(29,8),(34,8),(38,6),(43,7),(48,6),(52,9),(57,10),(61,15),(61,20),(57,23),(52,21),(48,20),(43,21),(38,19),(32,21),(26,20),(21,24)]))
for x,y in [(23,15),(30,10),(38,8),(46,9),(54,13),(58,19),(48,17),(39,15),(30,17),(21,22)]:
    shapes(curly,
        (shade,[(x-3,y+2),(x-2,y-1),(x+1,y-2),(x+4,y),(x+4,y+3),(x+2,y+4),(x+2,y+2),(x+1,y),(x-1,y),(x-2,y+3)]),
        (light,[(x-3,y),(x-1,y-2),(x+2,y-2),(x+3,y),(x+1,y-1),(x-1,y),(x-2,y+1)]))
layers['character_hair_curly_top']=curly

topknot=[row.copy() for row in buzz]
shapes(topknot,
    (edge,[(33,10),(33,6),(35,3),(39,1),(44,1),(48,3),(49,6),(49,9),(46,12),(43,13),(36,13)]),
    (mid,[(35,9),(35,6),(38,4),(42,3),(46,4),(47,6),(47,9),(44,11),(38,11)]),
    (light,[(36,7),(38,5),(41,4),(44,4),(41,6),(38,7),(36,9)]),
    (shade,[(40,10),(44,8),(47,6),(46,9),(43,11),(40,11)]))
box(topknot,36,12,9,2,'#484848');box(topknot,37,12,7,1,'#989898')
layers['character_hair_top_knot']=topknot

puff=blank()
shapes(puff,
    (edge,[(4,18),(3,14),(5,11),(5,8),(9,6),(10,3),(15,3),(18,0),(23,1),(27,0),(31,2),(35,2),(38,5),(42,6),(43,10),(46,13),(45,17),(46,20),(43,24),(39,27),(35,30),(25,32),(19,31),(15,32),(11,29),(7,28),(6,24),(3,21)]),
    (shade,[(6,17),(6,12),(8,9),(12,8),(13,5),(17,5),(20,3),(24,4),(28,3),(32,5),(35,5),(38,8),(41,9),(42,13),(44,15),(43,20),(39,23),(35,27),(27,29),(20,28),(16,29),(12,26),(9,25),(9,21)]),
    (mid,[(8,15),(9,11),(13,10),(15,6),(20,5),(23,4),(28,5),(32,6),(35,8),(38,9),(40,12),(40,16),(37,20),(32,23),(25,24),(19,23),(13,22),(10,19)]))
for x,y in [(12,14),(19,9),(27,8),(34,11),(38,16),(30,17),(22,16),(15,20),(23,23)]:
    shapes(puff,
        (shade,[(x-3,y+2),(x-2,y-1),(x+1,y-2),(x+4,y),(x+3,y+3),(x+2,y+4),(x+2,y+1),(x,y),(x-2,y+3)]),
        (light,[(x-3,y),(x-1,y-2),(x+2,y-2),(x+3,y),(x+1,y-1),(x-1,y),(x-2,y+1)]))
# The larger, scalloped puff sits behind the swept hairline.
layers['character_hair_high_puff_back']=puff
puff_front=blank()
# Keep a smooth, low hairline beneath the puff.
shapes(puff_front,
    (edge,[(12,27),(15,20),(21,16),(30,13),(38,12),(47,13),(57,16),(65,21),(68,28),(65,35),(60,36),(57,29),(51,25),(43,22),(38,21),(30,25),(23,29),(20,36),(16,35)]),
    (mid,[(16,26),(18,21),(24,18),(31,16),(39,15),(47,16),(56,19),(62,23),(64,28),(62,32),(58,26),(51,23),(43,19),(39,18),(33,21),(26,24),(20,29),(18,32)]),
    (light,[(20,21),(27,18),(34,16),(38,16),(33,18),(26,20),(21,24)]),
    (shade,[(38,15),(41,15),(42,19),(46,22),(41,20),(38,18)]))
layers['character_hair_high_puff']=puff_front

side_braid=parted_crown()
centres=[(60,31),(61,37),(60,43),(58,49),(56,55),(54,61),(53,66)]
outline=[(x+max(2,5-i//2),y) for i,(x,y) in enumerate(centres)]
outline += [(51,70),(49,67)]
outline += [(x-max(2,5-i//2),y) for i,(x,y) in reversed(list(enumerate(centres)))]
polygon(side_braid,outline,edge)
for i,(x,y) in enumerate(centres[:-1]):
    w=4 if i<3 else 3
    # Two overlapping ribbons cross the centre of each plait section.
    shapes(side_braid,
        (shade,[(x-w,y),(x-1,y-1),(x+2,y+2),(x+1,y+4),(x-w,y+2)]),
        (mid,[(x-w+1,y),(x-1,y),(x+2,y+3),(x,y+3),(x-w+1,y+1)]),
        (light,[(x-w+1,y),(x-1,y),(x+1,y+2),(x-1,y+1),(x-w+1,y+1)]),
        (shade,[(x+w,y+1),(x+1,y+2),(x-2,y+5),(x-1,y+6),(x+w,y+3)]),
        (mid,[(x+w-1,y+1),(x+1,y+3),(x-1,y+5),(x+1,y+5),(x+w-1,y+3)]))
box(side_braid,51,64,5,2,shade)
shapes(side_braid,(mid,[(51,66),(55,66),(54,68),(51,70),(50,68)]))
layers['character_hair_side_braid']=side_braid
layers['character_shoes']=decode_layer('shoes')
shoe_details=blank()
box(shoe_details,24,109,14,1,'#AAA4AA');box(shoe_details,44,109,14,1,'#AAA4AA')
box(shoe_details,28,105,6,1,'#E0D9D0');box(shoe_details,47,105,6,1,'#E0D9D0')
layers['character_shoe_details']=shoe_details
glasses=blank()
for x in (21,43):
    box(glasses,x+1,33,16,2,'#22191C')
    box(glasses,x,35,2,10,'#22191C');box(glasses,x+16,35,2,10,'#22191C')
    box(glasses,x+2,45,14,2,'#22191C')
box(glasses,39,34,4,2,'#22191C')
box(glasses,18,33,4,2,'#22191C');box(glasses,60,33,4,2,'#22191C')
layers['character_accessory_glasses']=glasses
headband=blank()
polygon(headband,[(19,25),(24,23),(58,23),(63,25),(63,29),(57,28),(24,28),(19,29)],'#2A2028')
box(headband,22,25,38,2,'#C95052');box(headband,39,25,3,2,'#F0E5DA')
layers['character_accessory_headband']=headband
for name in ('tee','tank','sweatshirt','hoodie'):
    details=blank()
    box(details,47,70,4,1,'#EDE7DF');box(details,49,80,1,2,'#C95052')
    if name=='hoodie':
        box(details,36,66,1,5,'#EDE7DF');box(details,44,66,1,5,'#EDE7DF')
    layers['character_top_'+name+'_details']=details

vest_details=blank()
box(vest_details,40,67,1,14,'#D3C9BF')
box(vest_details,39,66,2,3,'#E8DFD2');box(vest_details,40,68,1,1,'#675C60')
for x in (30,45):
    box(vest_details,x,76,5,1,'#493B44');box(vest_details,x,75,5,1,'#B5A7A0')
box(vest_details,46,69,4,2,'#E3DED7');box(vest_details,47,69,2,1,'#C95052')
layers['character_top_zip_vest_details']=vest_details
track_details=blank()
for x in (27,52):
    box(track_details,x+1,88,1,13,'#E3DED7')
    box(track_details,x+2 if x==27 else x,88,1,13,'#C95052')
layers['character_bottom_track_pants_details']=track_details


def paths(grid,tint=None):
    colors=defaultdict(list)
    for y,row in enumerate(grid):
        x=0
        while x<WIDTH:
            c=row[x]
            end=x+1
            while end<WIDTH and row[end]==c:
                end+=1
            if c:
                if tint:
                    alpha=c[1:3] if len(c)==9 else ''
                    rgb=c[-6:]
                    c='#'+alpha+''.join(f'{int(rgb[i:i+2],16)*int(tint[i+1:i+3],16)//255:02X}' for i in (0,2,4))
                colors[c].append(f'M{x},{y}h{end-x}v1h{x-end}Z')
            x=end
    return [{'fillColor':color,'pathData':''.join(runs)} for color,runs in colors.items()]


def compose(sex='male',hair='crop',hair_color='#625867'):
    order=[]
    if hair in ('ponytail','bun','bob','long','space_buns','wavy_lob'):
        order.append(('character_hair_'+hair+'_back',hair_color))
    order.append(('character_body_'+sex,'#FFC3A1'))
    if hair in ('space_buns','twin_braids','wavy_lob'):
        order.append(('character_hair_part_scalp','#FFC3A1'))
    if hair=='mohawk':
        order.append(('character_hair_mohawk_scalp','#FFC3A1'))
    if hair=='curtains':
        order.append(('character_hair_curtains_scalp','#FFC3A1'))
    order += [('character_face_'+sex,None),('character_brows_'+sex,None),
        ('character_eyes_white_'+sex,None),('character_eyes_'+sex,'#201217'),('character_eye_highlights_'+sex,None),
        ('character_bottom_joggers_'+sex,'#535463'),('character_top_tee_'+sex,'#E3DED7'),
        ('character_top_tee_details',None),('character_shoes','#535463'),
        ('character_shoe_details',None)]
    order.append(('character_hair_'+hair,hair_color))
    return [p for name,tint in order for p in paths(layers[name],tint)]


def xml_content(items):
    root=ET.Element('vector',{f'{{{ANDROID}}}{k}':v for k,v in {
        'width':f'{WIDTH}dp','height':f'{HEIGHT}dp','viewportWidth':str(WIDTH),'viewportHeight':str(HEIGHT)}.items()})
    for i,attrs in enumerate(items):
        ET.SubElement(root,'path',{f'{{{ANDROID}}}{k}':v for k,v in {'name':f'pixel_cluster_{i}',**attrs}.items()})
    ET.indent(root,space='    ')
    return '<!-- TAMO editable pixel layers. Source: tools/build_character_assets.py. -->\n'+ET.tostring(root,encoding='unicode')+'\n'


outputs={f'{name}.xml':xml_content(paths(grid)) for name,grid in layers.items()}
outputs['tamo_character.xml']=xml_content(compose())
outputs['tamo_character_male.xml']=xml_content(compose())
outputs['tamo_character_female.xml']=xml_content(compose(sex='female',hair='ponytail',hair_color='#AD5345'))
for name,content in outputs.items():
    target=DEST/name
    if '--check' in sys.argv:
        assert target.read_text(encoding='utf-8')==content,f'Outdated vector: {name}'
    else:
        target.write_text(content,encoding='utf-8')
print(f'{"Checked" if "--check" in sys.argv else "Wrote"} {len(outputs)} native XML pixel layers ({WIDTH} x {HEIGHT}).')
