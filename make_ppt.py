from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

# ── Palette ─────────────────────────────────────────────────────
RED    = RGBColor(0xCC, 0x00, 0x00)
WHITE  = RGBColor(0xFF, 0xFF, 0xFF)
DARK   = RGBColor(0x1A, 0x1A, 0x2E)
GRAY   = RGBColor(0xE8, 0xE8, 0xE8)
LIGHT  = RGBColor(0xF7, 0xF7, 0xF7)
ACCENT = RGBColor(0xFF, 0xD7, 0x00)
BLUE   = RGBColor(0x22, 0x44, 0x88)
MID    = RGBColor(0x55, 0x55, 0x55)

prs = Presentation()
prs.slide_width  = Inches(13.33)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]

# ── Helpers ──────────────────────────────────────────────────────
def bg(slide, color):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = color

def rect(slide, l, t, w, h, color):
    s = slide.shapes.add_shape(1, Inches(l), Inches(t), Inches(w), Inches(h))
    s.fill.solid()
    s.fill.fore_color.rgb = color
    s.line.fill.background()
    return s

def txb(slide, l, t, w, h, text, size=20, bold=False,
        color=WHITE, align=PP_ALIGN.LEFT, italic=False):
    tb = slide.shapes.add_textbox(Inches(l), Inches(t), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.alignment = align
    run = p.add_run()
    run.text = text
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = color
    run.font.italic = italic
    return tb

def bullets(slide, l, t, w, h, items, size=16, color=DARK, gap=5):
    tb = slide.shapes.add_textbox(Inches(l), Inches(t), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    for i, item in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.space_before = Pt(gap)
        run = p.add_run()
        run.text = "▸  " + item
        run.font.size = Pt(size)
        run.font.color.rgb = color

def header(slide, title, sub=None):
    rect(slide, 0, 0, 13.33, 1.25, RED)
    txb(slide, 0.4, 0.1, 12.5, 0.65, title,
        size=30, bold=True, color=WHITE)
    if sub:
        txb(slide, 0.4, 0.75, 12.5, 0.38, sub, size=14, color=ACCENT)

def footer(slide):
    rect(slide, 0, 7.18, 13.33, 0.32, DARK)
    txb(slide, 0.4, 7.20, 12.5, 0.26,
        "CSYE7374  ·  Northeastern University  ·  2026",
        size=11, color=RGBColor(0x99, 0x99, 0x99))

def img_placeholder(slide, l, t, w, h, label="[ Insert Screenshot Here ]"):
    s = slide.shapes.add_shape(1, Inches(l), Inches(t), Inches(w), Inches(h))
    s.fill.solid()
    s.fill.fore_color.rgb = RGBColor(0xDD, 0xDD, 0xDD)
    s.line.color.rgb = RGBColor(0xAA, 0xAA, 0xAA)
    s.line.width = Pt(1.5)
    txb(slide, l+0.1, t + h/2 - 0.25, w-0.2, 0.5,
        label, size=14, color=MID, align=PP_ALIGN.CENTER, italic=True)
    return s

def set_notes(slide, text):
    notes_slide = slide.notes_slide
    tf = notes_slide.notes_text_frame
    tf.text = text

# ═══════════════════════════════════════════════════════════════
# SLIDE 1 — Title / Summary
# ═══════════════════════════════════════════════════════════════
s1 = prs.slides.add_slide(BLANK)
bg(s1, DARK)

rect(s1, 0, 0, 5.6, 7.5, RED)
txb(s1, 0.35, 0.9,  5.0, 0.55, "CSYE 7374", size=18, bold=True, color=ACCENT, italic=True)
txb(s1, 0.35, 1.55, 5.0, 2.2,  "Northeastern\nCourse\nChatbot",
    size=38, bold=True, color=WHITE)
txb(s1, 0.35, 4.0,  5.0, 0.45, "Team M. K.", size=16, color=WHITE)
txb(s1, 0.35, 4.5,  5.0, 0.45, "Prof. Yusuf Ozbek", size=16, color=RGBColor(0xFF,0xCC,0xCC))
txb(s1, 0.35, 5.1,  5.0, 0.4,  "April 2026", size=14, color=RGBColor(0xFF,0xCC,0xCC))

txb(s1, 6.0, 1.3, 6.9, 0.55, "What is this?", size=22, bold=True, color=ACCENT)
bullets(s1, 6.0, 2.0, 6.9, 4.2,
    ["Course Q&A chatbot for Northeastern University",
     "Built on Java 17 + Akka Actor Model + Akka HTTP",
     "Handles 3 query types: Course Info, Schedule, FAQ",
     "12 mock NEU courses  ·  7 recognized intents",
     "Fully message-driven — no shared state, no locks"],
    size=17, color=WHITE)

footer(s1)
set_notes(s1,
"Welcome. This is the Northeastern Course Chatbot, built for CSYE7374 using the Akka Actor Model.\n\n"
"The key idea: a student can ask natural language questions about courses — prerequisites, schedule, instructor — "
"and the system routes the request through a chain of actors to return a structured answer.\n\n"
"Everything runs locally via Akka HTTP. No external dependencies.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 2 — Tools & Technologies
# ═══════════════════════════════════════════════════════════════
s2 = prs.slides.add_slide(BLANK)
bg(s2, LIGHT)
header(s2, "Tools & Technologies")
footer(s2)

tech = [
    ("Java 17",          "Language & Runtime", RED),
    ("Akka Typed 2.9",   "Actor Model",        DARK),
    ("Akka HTTP 10.6",   "HTTP Layer",          BLUE),
    ("Jackson",          "JSON Serialization",  RGBColor(0x55,0x33,0x00)),
    ("Maven",            "Build Tool",          RGBColor(0x44,0x44,0x44)),
    ("JUnit 5 + TestKit","Testing",             RGBColor(0x0,0x55,0x33)),
]

col_w, tile_h = 4.0, 1.5
for i, (name, role, color) in enumerate(tech):
    row, col = divmod(i, 3)
    lft = 0.3 + col * (col_w + 0.25)
    top = 1.45 + row * (tile_h + 0.25)
    rect(s2, lft, top, col_w, tile_h, color)
    txb(s2, lft+0.2, top+0.15, col_w-0.3, 0.6, name,
        size=22, bold=True, color=WHITE)
    txb(s2, lft+0.2, top+0.85, col_w-0.3, 0.45, role,
        size=13, color=RGBColor(0xCC,0xCC,0xCC))

img_placeholder(s2, 0.3, 4.65, 12.73, 2.2,
                "[ Insert: pom.xml or IntelliJ project screenshot ]")

set_notes(s2,
"Our stack is intentionally minimal.\n\n"
"Java 17 because it pairs cleanly with the Akka Typed Java DSL — no Scala required.\n"
"Akka Typed Actors provide the concurrency model the course requires.\n"
"Akka HTTP integrates directly with the actor system, keeping everything in one runtime.\n"
"Jackson handles all JSON serialization over the REST API.\n"
"Maven for the build, JUnit 5 + Akka TestKit for unit testing actor behavior.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 3 — Features Implemented
# ═══════════════════════════════════════════════════════════════
s3 = prs.slides.add_slide(BLANK)
bg(s3, LIGHT)
header(s3, "Features Implemented")
footer(s3)

feats_left = [
    "POST /api/chat  —  stateful per-session Q&A",
    "7 recognized intents (GREETING → UNKNOWN)",
    "Regex-based entity extraction (course codes)",
    "GET /api/courses/{code}  —  single course lookup",
    "GET /api/courses/search  —  keyword search",
]
feats_right = [
    "Session isolation — one actor per user",
    "Graceful fallback for missing entities",
    "Friendly 'not found' for unknown courses",
    "GET /api/health  —  liveness endpoint",
    "Single-page Web UI served via Akka HTTP",
]

rect(s3, 0.3, 1.35, 5.9, 5.85, DARK)
txb(s3, 0.5, 1.45, 5.6, 0.5, "Core Chat & API", size=16, bold=True, color=ACCENT)
bullets(s3, 0.5, 2.0, 5.6, 4.8, feats_left, size=16, color=WHITE, gap=8)

rect(s3, 6.4, 1.35, 5.9, 5.85, RGBColor(0x28,0x28,0x48))
txb(s3, 6.6, 1.45, 5.6, 0.5, "Session & UX", size=16, bold=True, color=ACCENT)
bullets(s3, 6.6, 2.0, 5.6, 4.8, feats_right, size=16, color=WHITE, gap=8)

rect(s3, 6.25, 1.35, 0.12, 5.85, RED)

set_notes(s3,
"We implemented 10 features end-to-end.\n\n"
"On the left: the core chat pipeline — POST /api/chat is the main endpoint, "
"it handles stateful conversation using session IDs. "
"The intent recognizer classifies 7 different types of questions, "
"and a regex extractor pulls course codes like CS5800 or CSYE7374 from the message.\n\n"
"On the right: session isolation — every user gets their own actor, so there is no way "
"for sessions to interfere with each other. "
"Edge cases are handled: missing course code triggers a clarifying question, "
"unknown code gets a friendly error, and unrecognized input has a fallback.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 4 — Implementation Details
# ═══════════════════════════════════════════════════════════════
s4 = prs.slides.add_slide(BLANK)
bg(s4, LIGHT)
header(s4, "Implementation Details", "Async two-hop message chain")
footer(s4)

steps = [
    ("1", "HTTP Request arrives",           "Akka HTTP route parses JSON"),
    ("2", "SessionManagerActor",            "Looks up or spawns UserSessionActor"),
    ("3", "UserSessionActor  →  ctx.ask()", "Sends Classify to IntentRecognitionActor"),
    ("4", "IntentReady callback",           "Routes to CourseDataActor if entity found"),
    ("5", "CourseDataActor reply",          "ResponseBuilder formats the answer"),
]

for i, (num, title, detail) in enumerate(steps):
    y = 1.4 + i * 1.05
    rect(s4, 0.3, y, 0.55, 0.75, RED)
    txb(s4, 0.3, y+0.12, 0.55, 0.5, num, size=22, bold=True,
        color=WHITE, align=PP_ALIGN.CENTER)
    rect(s4, 1.0, y, 5.5, 0.75, DARK)
    txb(s4, 1.15, y+0.05, 5.2, 0.35, title, size=15, bold=True, color=WHITE)
    txb(s4, 1.15, y+0.42, 5.2, 0.28, detail, size=12,
        color=RGBColor(0xAA,0xAA,0xAA))
    if i < len(steps)-1:
        txb(s4, 0.42, y+0.8, 0.4, 0.2, "↓", size=14,
            color=ACCENT, align=PP_ALIGN.CENTER)

img_placeholder(s4, 7.0, 1.35, 5.9, 5.85,
                "[ Insert: UserSessionActor.java code screenshot ]")

set_notes(s4,
"This slide shows how a single chat message travels through the system.\n\n"
"Step 1: Akka HTTP receives the POST request and parses the JSON.\n"
"Step 2: SessionManagerActor either finds the existing UserSessionActor for this session ID, "
"or spawns a new one.\n"
"Step 3: UserSessionActor uses ctx.ask() — a non-blocking async call — "
"to send the message to IntentRecognitionActor for classification.\n"
"Step 4: When the intent comes back, if a course code was extracted, "
"it fires another ctx.ask() to CourseDataActor.\n"
"Step 5: The course data comes back, ResponseBuilder formats the reply, "
"and it's sent back through the HTTP replyTo reference.\n\n"
"At no point does any thread block. Everything is message-driven.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 5 — Akka Actor Hierarchy  (no connectors — Keynote-safe)
# ═══════════════════════════════════════════════════════════════
s5 = prs.slides.add_slide(BLANK)
bg(s5, DARK)
header(s5, "Akka Actor Hierarchy", "Typed actor tree — all communication via messages")
footer(s5)

def abox(slide, l, t, w, h, label, sub=None, bg_col=RED):
    rect(slide, l, t, w, h, bg_col)
    txb(slide, l+0.12, t+0.1, w-0.24, 0.38,
        label, size=15, bold=True, color=WHITE)
    if sub:
        txb(slide, l+0.12, t+0.46, w-0.24, 0.28,
            sub, size=11, color=RGBColor(0xCC,0xCC,0xCC))

# Root
abox(s5, 5.17, 1.45, 3.0, 0.82, "ActorSystem / Guardian",
     "RootBehavior.java", bg_col=RGBColor(0x88,0,0))

# Arrow down from root — plain textbox, no connector
txb(s5, 5.17, 2.27, 3.0, 0.62,
    "spawns  ↓  ↙  ↘", size=13, color=ACCENT, align=PP_ALIGN.CENTER, italic=True)

# Level 2
abox(s5, 0.4,  2.9, 3.3, 0.82, "SessionManagerActor",
     "Routes sessionId → child", bg_col=RED)
abox(s5, 5.17, 2.9, 3.0, 0.82, "CourseDataActor",
     "Map<code,Course> — singleton", bg_col=BLUE)
abox(s5, 9.6,  2.9, 3.3, 0.82, "IntentRecognitionActor",
     "Stateless — regex classifier", bg_col=BLUE)

# Arrow down from SessionManager
txb(s5, 0.4, 3.72, 3.3, 0.5, "spawn()  ↓", size=12, color=ACCENT, align=PP_ALIGN.CENTER, italic=True)

# Level 3
abox(s5, 0.4, 4.28, 3.3, 0.82, "UserSessionActor  (\u00d7N)",
     "One per sessionId — isolated", bg_col=RGBColor(0x44,0x44,0x55))

# ctx.ask arrows as text labels
txb(s5, 4.0, 4.6, 1.5, 0.4, "ctx.ask() →", size=11, color=ACCENT, italic=True)
txb(s5, 4.0, 4.0, 1.5, 0.4, "ctx.ask() →", size=11, color=ACCENT, italic=True)

txb(s5, 0.4, 5.35, 12.5, 0.45,
    "HTTP  →  SessionManager  →  UserSessionActor  →  [ IntentActor + CourseDataActor ]  →  HTTP reply",
    size=13, color=RGBColor(0x88,0xBB,0xFF), align=PP_ALIGN.CENTER)

set_notes(s5,
"This is the actor tree.\n\n"
"At the top is the Guardian — RootBehavior — which spawns three singleton children at startup.\n\n"
"SessionManagerActor is the entry point for all chat requests. "
"It maintains a map of active sessions and spawns a new UserSessionActor on demand for each unique session ID.\n\n"
"CourseDataActor holds all 12 courses in memory. It is a single actor, so it never needs a lock — "
"only one message is processed at a time.\n\n"
"IntentRecognitionActor is stateless. It can be shared by all sessions concurrently.\n\n"
"UserSessionActor is where the actual conversation logic lives. "
"Each user has one — their state is completely isolated from everyone else.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 6 — Feature Details & Screenshots
# ═══════════════════════════════════════════════════════════════
s6 = prs.slides.add_slide(BLANK)
bg(s6, LIGHT)
header(s6, "Feature Details & Screenshots")
footer(s6)

rect(s6, 0.3, 1.35, 4.2, 5.85, DARK)
txb(s6, 0.5, 1.45, 3.9, 0.45, "7 Intents", size=16, bold=True, color=ACCENT)

intents = ["GREETING", "COURSE_INFO", "SCHEDULE",
           "PREREQUISITES", "INSTRUCTOR", "FAQ", "UNKNOWN (fallback)"]
colors_i = [RED, RED, BLUE, BLUE, RED, BLUE, RGBColor(0x44,0x44,0x44)]
y = 1.98
for intent, c in zip(intents, colors_i):
    rect(s6, 0.5, y, 3.8, 0.62, c)
    txb(s6, 0.65, y+0.12, 3.5, 0.38, intent, size=13, bold=True, color=WHITE)
    y += 0.68

img_placeholder(s6, 4.8, 1.35, 8.2, 2.7,
                "[ Insert: Browser chat UI screenshot ]")
img_placeholder(s6, 4.8, 4.2,  8.2, 2.7,
                "[ Insert: Terminal logs / curl output screenshot ]")

set_notes(s6,
"On the left are the 7 intents our classifier handles. "
"Each one is triggered by specific keywords or patterns in the user message.\n\n"
"Top right placeholder — add a screenshot of the browser UI showing a live conversation. "
"Good examples: 'Who teaches CSYE7374?' (returns Yusuf Ozbek), "
"'What are the prereqs for CS5800?', 'list all courses'.\n\n"
"Bottom right placeholder — add a terminal screenshot showing the Akka log output. "
"It will show session spawn messages and per-session log lines, "
"demonstrating the actor isolation live.\n\n"
"You can also show a curl command result here if you prefer the raw API view.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 7 — Other Features
# ═══════════════════════════════════════════════════════════════
s7 = prs.slides.add_slide(BLANK)
bg(s7, LIGHT)
header(s7, "Other Features")
footer(s7)

cards = [
    ("Defensive Design",  RED,  [
        "Missing entity → clarifying question",
        "Unknown code → friendly error",
        "UNKNOWN intent → graceful fallback",
    ]),
    ("Observability",  BLUE,  [
        "SLF4J + Logback logging",
        "Per-session log prefix [sessionId]",
        "GET /api/health liveness probe",
    ]),
    ("Extensibility",  RGBColor(0x22,0x55,0x22),  [
        "IntentActor is plug-and-play",
        "Swap rules → LLM with zero upstream changes",
        "CourseDataActor replaceable with real DB",
    ]),
    ("Testing",  RGBColor(0x44,0x22,0x55),  [
        "JUnit 5 for intent classification",
        "Akka TestKit for actor behavior",
        "HTTP route tests via Akka TestKit",
    ]),
]

cw = 6.3
for i, (title, color, items) in enumerate(cards):
    row, col = divmod(i, 2)
    l = 0.3 + col * (cw + 0.4)
    t = 1.4 + row * 2.7
    rect(s7, l, t, cw, 2.5, color)
    txb(s7, l+0.2, t+0.12, cw-0.3, 0.48, title,
        size=18, bold=True, color=WHITE)
    bullets(s7, l+0.2, t+0.7, cw-0.3, 1.6, items, size=15, color=WHITE, gap=6)

set_notes(s7,
"Four additional areas worth highlighting:\n\n"
"Defensive Design — the chatbot never crashes on bad input. "
"Missing a course code? It asks. Code doesn't exist? Friendly message. "
"No intent matched? It has a fallback response.\n\n"
"Observability — every message is logged with a session prefix so you can trace "
"any conversation in the terminal output.\n\n"
"Extensibility — the IntentRecognitionActor was designed as a plug-in boundary. "
"We can replace the regex rules with a Claude API call without touching UserSessionActor at all.\n\n"
"Testing — we have JUnit tests for the classifier, Akka TestKit tests for actor message behavior, "
"and HTTP route tests.")

# ═══════════════════════════════════════════════════════════════
# SLIDE 8 — Anything We Want You to See
# ═══════════════════════════════════════════════════════════════
s8 = prs.slides.add_slide(BLANK)
bg(s8, DARK)
header(s8, "Anything We Want You to See")
footer(s8)

rect(s8, 0.3, 1.35, 5.8, 5.85, RED)
txb(s8, 0.5, 1.6,  5.4, 1.8,
    "Zero synchronized.\nZero locks.\nZero shared state.",
    size=26, bold=True, color=WHITE)
txb(s8, 0.5, 3.6,  5.4, 0.5,
    "The actor model gives us all that for free.",
    size=15, color=RGBColor(0xFF,0xCC,0xCC), italic=True)
txb(s8, 0.5, 4.4,  5.4, 1.0,
    "~600 lines of Java\n12 courses  ·  7 intents  ·  4 actor types",
    size=16, bold=True, color=ACCENT)
txb(s8, 0.5, 5.6,  5.4, 0.45,
    "CSYE7374 is in the mock data. Instructor: Yusuf Ozbek.",
    size=13, color=WHITE, italic=True)

img_placeholder(s8, 6.4, 1.35, 6.6, 2.8,
                "[ Insert: demo highlight screenshot ]")
img_placeholder(s8, 6.4, 4.35, 6.6, 2.85,
                "[ Insert: code or architecture screenshot ]")

set_notes(s8,
"The biggest thing we want to show: we wrote zero synchronized blocks, zero locks, zero shared mutable state — "
"and yet the system handles multiple concurrent users correctly. The actor model enforces this automatically.\n\n"
"Also worth noting: this course itself — CSYE7374 — is one of the 12 courses in the mock dataset, "
"and the instructor field is set to Yusuf Ozbek. "
"So asking 'Who teaches CSYE7374?' returns the professor's own name.\n\n"
"Top right: add a screenshot of your favorite demo moment — maybe the CSYE7374 instructor query.\n"
"Bottom right: add a code snippet or the architecture diagram.\n\n"
"If time allows, do a live demo: start the server, open localhost:8080, and type a few questions.")

# ── Save ─────────────────────────────────────────────────────────
out = "/Users/wangruogu/IdeaProjectss/final/CSYE7374_Chatbot_Presentation.pptx"
prs.save(out)
print("Saved:", out)
