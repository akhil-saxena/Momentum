"""Builds the store screenshots: each capture in a rounded frame on a soft colour, with a
headline above it and a line of explanation below."""
import sys, os
from PIL import Image, ImageDraw, ImageFont

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HERE = REPO + '/store-listing/screenshots/raw'
FONT = REPO + '/app/src/main/res/font/plus_jakarta_sans.ttf'
OUT = REPO + '/store-listing/screenshots'
INK, MUTED, FRAME = '#172E42', '#4F6272', '#172E42'

def font(size, weight):
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_axes([weight])
    except Exception:
        pass
    return f

def clean_status_bar(im, height):
    """Paints over the status bar with the colour just beneath it."""
    im = im.copy()
    colour = im.getpixel((6, height + 4))
    ImageDraw.Draw(im).rectangle((0, 0, im.width, height), fill=colour)
    return im

def rounded(im, radius):
    mask = Image.new('L', im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, im.width - 1, im.height - 1), radius, fill=255)
    out = Image.new('RGBA', im.size)
    out.paste(im, (0, 0), mask)
    return out

def centred(draw, text, y, fnt, fill, width):
    w = draw.textlength(text, font=fnt)
    draw.text(((width - w) / 2, y), text, font=fnt, fill=fill)

def compose(src, name, title, subtitle, bg, size, status, shot_h, title_y, title_size, sub_size, border, radius):
    W, H = size
    canvas = Image.new('RGB', size, bg)
    d = ImageDraw.Draw(canvas)
    centred(d, title, title_y, font(title_size, 800), INK, W)
    shot = clean_status_bar(Image.open(f'{HERE}/raw_{src}.png').convert('RGB'), status)
    shot_w = round(shot.width * shot_h / shot.height)
    shot = rounded(shot.resize((shot_w, shot_h), Image.LANCZOS), radius)
    x = (W - shot_w) // 2
    y = title_y + round(title_size * 1.9)
    # A soft shadow, then the frame, then the screen.
    shadow = Image.new('RGBA', size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (x - border, y - border + 14, x + shot_w + border, y + shot_h + border + 14), radius + border, fill=(23, 46, 66, 38))
    from PIL import ImageFilter
    canvas.paste(Image.alpha_composite(canvas.convert('RGBA'), shadow.filter(ImageFilter.GaussianBlur(22))).convert('RGB'))
    d = ImageDraw.Draw(canvas)
    d.rounded_rectangle((x - border, y - border, x + shot_w + border, y + shot_h + border), radius + border, fill=FRAME)
    canvas.paste(shot, (x, y), shot)
    if subtitle:
        centred(d, subtitle, y + shot_h + border + round(sub_size * 1.25), font(sub_size, 500), MUTED, W)
    os.makedirs(os.path.dirname(f'{OUT}/{name}'), exist_ok=True)
    canvas.save(f'{OUT}/{name}', optimize=True)
    return canvas

# Play allows images up to 2:1, so the canvas is 1080x2160 with a 20:9 phone screen inside.
PHONE = dict(size=(1080, 2160), status=66, shot_h=1680, title_y=96, title_size=64, sub_size=36, border=14, radius=52)
phone = [
    ('today',    '1-today.png',    'Your whole day in one list', 'Tasks, habits and goals together',            '#DDEBD0'),
    ('habits',   '2-habits.png',   'Build habits that stick',    'Streaks, reminders and one-tap check-ins',    '#DCEBF7'),
    ('tasks',    '3-tasks.png',    'Tasks in the order you want', 'Flag what matters, add steps, drag to arrange', '#FBE9CC'),
    ('goal_detail', '4-goals.png', 'Goals you can measure',      'Know how much to do today to stay on track',  '#E6DDF6'),
    ('journal',  '5-journal.png',  'A journal for every day',    'Moods, photos and a look back a year',        '#F6DCE6'),
    ('notes',    '6-notes.png',    'Notes with checklists',      'Pin what matters and link notes to goals',    '#D5EEEA'),
    ('calendar', '7-calendar.png', 'The month at a glance',      'Goals, tasks and habits on one calendar',     '#DCEBF7'),
    ('review',   '8-review.png',   'Your week, reviewed', 'What got done, and how the days felt',    '#DDEBD0'),
]
sheet = [compose(s, 'phone/' + n, t, sub, bg, **PHONE) for s, n, t, sub, bg in phone]

TABLET = dict(size=(2560, 1600), status=50, shot_h=1180, title_y=96, title_size=84, sub_size=46, border=18, radius=40)
tablet = [
    ('tab_today',    '1-today.png',    'Your day, side by side',        'The scene and week on the left, the plan on the right', '#DDEBD0'),
    ('tab_goals',    '2-goals.png',    'Goals open beside the list',    'Pick one and keep the rest in view',                    '#E6DDF6'),
    ('tab_habits',   '3-habits.png',   'Habits and their patterns',     'Streaks, the week so far and which days hold',          '#DCEBF7'),
    ('tab_tasks',    '4-tasks.png',    'Room for every task',           'Two columns, in the order you choose',                  '#FBE9CC'),
    ('tab_calendar', '5-calendar.png', 'The month and the day together', 'Tap a date to see everything on it',                   '#D5EEEA'),
]
tabs = [compose(s, 'tablet/' + n, t, sub, bg, **TABLET) for s, n, t, sub, bg in tablet]

FOLD = dict(size=(2208, 1840), status=66, shot_h=1380, title_y=96, title_size=80, sub_size=44, border=18, radius=40)
fold = [
    ('fold_today',    '1-today.png',    'Made for the big screen too', 'Unfold and the day spreads into two panes', '#DDEBD0'),
    ('fold_habits',   '2-habits.png',   'Habits beside their history', 'Check in on the left, look back on the right', '#DCEBF7'),
    ('fold_calendar', '3-calendar.png', 'Month and day together',     'Everything on a date, without leaving the calendar', '#D5EEEA'),
]
folds = [compose(s, 'foldable/' + n, t, sub, bg, **FOLD) for s, n, t, sub, bg in fold]

print('done', len(sheet), len(tabs), len(folds))
