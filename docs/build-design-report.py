"""Build the AUT Phase 2 PDF from the committed SVGs. Python 3, reportlab, cairosvg, pypdf.
Run from repository root: python docs/build-design-report.py
"""
from pathlib import Path
from io import BytesIO
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.colors import HexColor, white
from reportlab.lib.utils import simpleSplit
from pypdf import PdfReader, PdfWriter, Transformation
import cairosvg

ROOT = Path(__file__).resolve().parent
UML = ROOT / 'uml' if (ROOT / 'uml').is_dir() else ROOT
OUT = ROOT / 'Software-Design-Phase2-Report.pdf'
BASE = 'd1c804be5927ad1a218f16542020e465b72763a3'
URL = 'https://github.com/Parastoo-Kahlaee/softwareEngProject-tina-parastoo'
INK=HexColor('#20354a'); ACCENT=HexColor('#176a69'); MUTED=HexColor('#526d83'); LIGHT=HexColor('#eaf2f8'); RULE=HexColor('#cbd5df')
P=A4; L=landscape(A4); writer=PdfWriter()
writer.add_metadata({'/Title':'Online Shop | Software Design Phase 2','/Author':'Parastoo Kahlaee; Tina Shakerian','/Subject':'Amirkabir University of Technology - Software Design Principles'})
TOTAL=11

def frame(c,size,number,section):
    w,h=size
    c.setFillColor(ACCENT);c.rect(0,h-8,w,8,fill=1,stroke=0)
    c.setFont('Helvetica-Bold',9);c.setFillColor(MUTED);c.drawString(34,h-29,'AUT  /  SOFTWARE DESIGN PRINCIPLES')
    c.setFont('Helvetica',9);c.drawRightString(w-34,h-29,section)
    c.setStrokeColor(RULE);c.line(34,36,w-34,36)
    c.setFont('Helvetica',8);c.setFillColor(MUTED);c.drawString(34,22,'ONLINE SHOP  |  PHASE 2  |  JAVA 17')
    c.drawRightString(w-34,22,f'{number:02d} / {TOTAL:02d}')

def text(c,x,y,s,size=11,bold=False,color=INK):
    c.setFillColor(color);c.setFont('Helvetica-Bold' if bold else 'Helvetica',size);c.drawString(x,y,s)

def para(c,x,y,s,width,size=11,leading=16,bold=False,color=INK):
    font='Helvetica-Bold' if bold else 'Helvetica';c.setFont(font,size);c.setFillColor(color)
    for line in simpleSplit(s,font,size,width):
        c.drawString(x,y,line);y-=leading
    return y

def heading(c,x,y,s):
    text(c,x,y,s,15,True,ACCENT);return y-25

def page(size,number,section,draw,svg=None):
    b=BytesIO();c=canvas.Canvas(b,pagesize=size,invariant=1,pageCompression=1)
    frame(c,size,number,section);draw(c,*size);c.showPage();c.save();b.seek(0)
    page=PdfReader(b).pages[0]
    if svg:
        src=PdfReader(BytesIO(cairosvg.svg2pdf(url=str(UML/svg)))).pages[0]
        sw,sh=float(src.mediabox.width),float(src.mediabox.height)
        w,h=size;left,right=34,w-34;bottom,top=82,h-47
        scale=min((right-left)/sw,(top-bottom)/sh)
        xx=left+(right-left-sw*scale)/2;yy=bottom+(top-bottom-sh*scale)/2
        page.merge_transformed_page(src,Transformation().scale(scale).translate(xx,yy),over=True,expand=False)
    writer.add_page(page)

def cover(c,w,h):
    text(c,42,h-86,'AMIRKABIR UNIVERSITY OF TECHNOLOGY',10,True,ACCENT)
    text(c,42,h-106,'Faculty of Mathematics and Computer Science',12)
    text(c,42,h-172,'Online Shop',37,True)
    text(c,42,h-211,'Software Design Phase 2',25,True)
    text(c,42,h-239,'System modeling and SOLID refactoring',14,color=MUTED)
    c.setStrokeColor(RULE);c.line(42,h-263,w-42,h-263)
    text(c,42,h-293,'MEMBER 1',10,True,ACCENT);text(c,w/2+12,h-293,'MEMBER 2',10,True,ACCENT)
    text(c,42,h-316,'Parastoo Kahlaee',17,True);text(c,w/2+12,h-316,'Tina Shakerian',17,True)
    text(c,42,h-338,'Student ID: 40213429',11);text(c,w/2+12,h-338,'Student ID: 40213420',11)
    text(c,42,h-379,'Division of work',16,True)
    y=h-402
    y=para(c,42,y,'Parastoo: Phase 1 baseline and branches; archive comparison and SOLID review; inventory and stock audit, payment and password hashing refactors; regression checks; Windows launcher, Git rules, CI and README; payment Activity Diagram (PRs #1, #2, #3, #4, #6; integration PR #5).',w-84,10.5,15)
    y-=11
    y=para(c,42,y,'Tina: peer review of PR #5; product review and rating refactor with regression checks (PR #7); Class, Object, Component, Deployment and bonus Sequence diagrams; editable sources, final design report and README completion; member-2 integration PR.',w-84,10.5,15)
    y-=11;y=para(c,42,y,'Shared: final integration verification, develop-to-main release and course submission after peer approval.',w-84,10.5,15)
    y-=19;text(c,42,y,'Repository',10,True,ACCENT);y-=17
    text(c,42,y,URL,9.3,color=MUTED);c.linkURL(URL,(42,y-2,w-42,y+12),relative=0)
    y-=25;text(c,42,y,'Source baseline: '+BASE[:12]+'  |  December 2026',10,color=MUTED)

def intro(c,w,h):
    text(c,42,h-81,'System introduction',26,True)
    y=h-117
    y=para(c,42,y,'Online Shop is a Java 17 command-line application implementing the Phase 1 shopping workflows. Customers register, sign in, manage addresses and carts, browse or filter products, check out, pay, view orders and submit reviews after purchase. Managers create and edit products, adjust stock, inspect audit history and review orders. Prices are in TOMAN.',w-84,11,17)
    y-=16;y=heading(c,42,y,'Architecture and scope')
    y=para(c,42,y,'Main creates Shop and ShopCli. Shop owns the in-memory maps and lists; the CLI calls UserService, ProductService and OrderService. Domain objects enforce validation and preserve checkout snapshots. InventoryLedger records opening stock and stock adjustments, including purchases. PaymentService uses the injected PaymentGateway and shared payment attempt history. UserService delegates hashing to PasswordHasher. ProductReviewService owns eligibility, comments, rating replacement and averages while ProductService retains the public API and catalog search.',w-84,11,17)
    y-=16;y=heading(c,42,y,'Runtime boundaries')
    y=para(c,42,y,'The default gateway simulates charges in the same process, and reset tokens are printed by a local simulator. There is no database, network payment provider or external messaging system. Data is discarded when the JVM exits. The application runs via sh run.sh, run.bat, or the Maven executable JAR.',w-84,11,17)
    y-=16;y=heading(c,42,y,'Reading the UML views')
    y=para(c,42,y,'The class model is split into service, domain and supporting-type views to keep the labels legible. The object snapshot uses symbolic UUID aliases and is illustrative, not persisted data. The activity view is the original Member 1 SVG; the sequence view describes payment orchestration with alternate failure paths.',w-84,11,17)
    y-=16;y=heading(c,42,y,'Verification baseline')
    y=para(c,42,y,'Java source: '+BASE+' (PR #7 merge into member-2). The PR #7 CI workflow 47505325976 ran 92 checks on each of Ubuntu and Windows using JDK 17. The source and SVG diagrams are stored in docs/uml; the final peer review and release are separate approval gates.',w-84,10.5,15)
    c.linkURL(URL+'/actions/runs/47505325976',(42,y+3,w-42,y+33),relative=0)

def diagram_caption(s):
    def draw(c,w,h):
        para(c,34,60,s,w-68,9.2,12,color=MUTED)
    return draw

def solid(c,w,h):
    text(c,42,h-80,'SOLID refactoring summary',26,True)
    y=h-112
    rows=[('S  /  Single Responsibility','InventoryLedger owns audited stock mutation; PaymentService verifies receipts and settles attempts; UserService delegates credential derivation to PasswordHasher; ProductReviewService separates purchase eligibility, reviews and rating aggregation from catalog management. CLI entry points remain stable.'),
          ('O  /  Open/Closed','PaymentService accepts OrderService.PaymentGateway. Shop can be constructed with another gateway and no change is needed to the payment algorithm. UserService similarly accepts PasswordHasher; PBKDF2 remains the default. ProductService delegates review changes to the new service.'),
          ('L  /  Liskov Substitution','SimulatedGateway and injected test gateways implement the same charge contract. PaymentService checks verification, amount and reference independently; test gateways exercise rejected and duplicate receipts and a stock-change failure. A replacement hasher must preserve hash/matches behavior; only PBKDF2 is currently used.'),
          ('I  /  Interface Segregation','PaymentGateway exposes one charge operation; PasswordHasher exposes only hash and matches. Consumers need not depend on unrelated account, stock or catalog operations. ProductReviewService has focused methods for comments, ratings and averages.'),
          ('D  /  Dependency Inversion','PaymentService depends on the gateway interface and order/product lookup Functions supplied by OrderService. UserService receives PasswordHasher through its constructor. Shop selects concrete defaults. ProductReviewService still uses Shop and the PublicComment projection; this is a focused refactor, not a fully decoupled architecture.')]
    for title,body in rows:
        c.setFillColor(LIGHT);c.rect(42,y-7,w-84,23,fill=1,stroke=0);text(c,50,y,title,12,True,ACCENT);y-=24
        y=para(c,50,y,body,w-100,10.2,14.4);y-=12
    c.setStrokeColor(RULE);c.line(42,y+2,w-42,y+2);y-=13
    text(c,42,y,'Behavioral safeguards',12,True,ACCENT);y-=20
    para(c,42,y,'Rejected receipt or gateway exception: FAILED payment returned; no order or stock settlement. Failed post-charge recheck: FAILED recorded and validation error propagated before any stock deduction. Real-world charge compensation and concurrent stock transactions are outside the current simulated, single-process scope.',w-84,10,14)

page(P,1,'DESIGN REPORT',cover)
page(P,2,'SYSTEM OVERVIEW',intro)
page(L,3,'CLASS DIAGRAM / SERVICES',diagram_caption('Figure 1A. Composition of application services and the injected gateway and hashing contracts. Selected member signatures are abbreviated.'),'class-services.svg')
page(L,4,'CLASS DIAGRAM / DOMAIN',diagram_caption('Figure 1B. Core domain relationships: immutable checkout snapshots, UUID-linked payment and review records, and audited inventory history.'),'class-domain.svg')
page(L,5,'CLASS DIAGRAM / SUPPORT',diagram_caption('Figure 1C. Value types, enums and nested records. These complement the service and domain class views.'),'class-support.svg')
page(L,6,'OBJECT DIAGRAM',diagram_caption('Figure 2. A reachable snapshot after a successful purchase of two units of one product, followed by a rating and comment from the eligible buyer.'),'object.svg')
page(P,7,'ACTIVITY DIAGRAM',diagram_caption('Figure 3. Member 1 payment Activity Diagram (PR #6), embedded from docs/uml/payment-activity.svg without altering its source. Both rejected receipts and failed stock rechecks terminate safely.'),'payment-activity.svg')
page(L,8,'COMPONENT DIAGRAM',diagram_caption('Figure 4. Logical component boundaries and use dependencies; all components execute inside the same Java application.'),'component.svg')
page(L,9,'DEPLOYMENT DIAGRAM',diagram_caption('Figure 5. One local workstation and JVM. Compiled classes or the executable JAR share the same in-process memory model.'),'deployment.svg')
page(L,10,'SEQUENCE DIAGRAM / BONUS',diagram_caption('Figure 6. Payment orchestration using the public OrderService API, injected gateway, shared state and ledger; alternate fragments distinguish failures.'),'payment-sequence.svg')
page(P,11,'SOLID SUMMARY',solid)
writer.compress_identical_objects(remove_identicals=True,remove_orphans=True)
with OUT.open('wb') as f:writer.write(f)
print(OUT)
