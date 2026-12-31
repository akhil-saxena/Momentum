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

def compose(src, name, title, subtitle, bg, size, status, shot_h, title_y, title_size, sub_size, border, radius, other=None):
    W, H = size
    canvas = Image.new('RGB', size, bg)
    d = ImageDraw.Draw(canvas)
    centred(d, title, title_y, font(title_size, 800), INK, W)
    shot = clean_status_bar(Image.open(f'{HERE}/raw_{src}.png').convert('RGB'), status)
    if other:
        # The same screen in another theme, below a line from corner to corner.
        lower = clean_status_bar(Image.open(f'{HERE}/raw_{other}.png').convert('RGB'), status)
        big = Image.new('L', (shot.width * 2, shot.height * 2), 0)
        ImageDraw.Draw(big).polygon([(big.width, 0), (big.width, big.height), (0, big.height)], fill=255)
        shot.paste(lower, (0, 0), big.resize(shot.size, Image.LANCZOS))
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
    ('tasks',    '3-tasks.png',    'Tasks in the order you want', 'Flag what matters, add steps, move late ones on', '#FBE9CC'),
    ('goal_detail', '4-goals.png', 'Goals you can measure',      'Know how much to do today to stay on track',  '#E6DDF6'),
    ('journal',  '5-journal.png',  'A journal for every day',    'Moods, photos, tags and where you were',      '#F6DCE6'),
    ('notes',    '6-notes.png',    'Notes, your way',            'Lists, colours and photos, linked to goals',  '#D5EEEA'),
    ('calendar', '7-calendar.png', 'The month at a glance',      'Goals, tasks and habits on one calendar',     '#DCEBF7'),
    ('review',   '8-review.png',   'Your week, reviewed', 'What got done, and how the days felt',    '#DDEBD0'),
]
sheet = [compose(s, 'phone/' + n, t, sub, bg, **PHONE) for s, n, t, sub, bg in phone]
# The first version's look, white on one side and black on the other.
sheet.append(compose('rose', 'phone/9-rose.png', 'The original look is still here', 'Choose Rose in Settings, in white or black',
                     '#FBE1E7', other='rose_dark', **PHONE))

def page(name, title, subtitle, bg, rows, size=(1920, 3200), status=66, shot_h=1230, gap=52, border=12, radius=44):
    """Several captures on one page, in rows."""
    from PIL import ImageFilter
    W, H = size
    canvas = Image.new('RGB', size, bg)
    centred(ImageDraw.Draw(canvas), title, 150, font(124, 800), INK, W)
    centred(ImageDraw.Draw(canvas), subtitle, 322, font(62, 500), MUTED, W)
    y = 500
    for row in rows:
        shots = [clean_status_bar(Image.open(f'{HERE}/raw_{r}.png').convert('RGB'), status) for r in row]
        w = round(shots[0].width * shot_h / shots[0].height)
        x = (W - w * len(row) - gap * (len(row) - 1)) // 2
        for shot in shots:
            box = (x - border, y - border, x + w + border, y + shot_h + border)
            shadow = Image.new('RGBA', size, (0, 0, 0, 0))
            ImageDraw.Draw(shadow).rounded_rectangle(
                (box[0], box[1] + 14, box[2], box[3] + 14), radius + border, fill=(23, 46, 66, 38))
            canvas = Image.alpha_composite(canvas.convert('RGBA'), shadow.filter(ImageFilter.GaussianBlur(22))).convert('RGB')
            ImageDraw.Draw(canvas).rounded_rectangle(box, radius + border, fill=FRAME)
            shot = rounded(shot.resize((w, shot_h), Image.LANCZOS), radius)
            canvas.paste(shot, (x, y), shot)
            x += w + gap
        y += shot_h + 90
    canvas.save(f'{OUT}/{name}', optimize=True)
    return canvas

sheet.append(page('phone/10-rose-page.png', 'The original look is back', 'Rose, in white or black with pink', '#FBE1E7',
                  [('rose_today', 'rose_goal', 'rose_calendar'),
                   ('rose_dark_habits', 'rose_dark_journal', 'rose_dark_insights')]))

TABLET = dict(size=(2560, 1600), status=50, shot_h=1180, title_y=96, title_size=84, sub_size=46, border=18, radius=40)
tablet = [
    ('tab_today',    '1-today.png',    'Your day, side by side',        'The scene and week on the left, the plan on the right', '#DDEBD0'),
    ('tab_goals',    '2-goals.png',    'Goals open beside the list',    'Pick one and keep the rest in view',                    '#E6DDF6'),
    ('tab_habits',   '3-habits.png',   'Habits and their patterns',     'Streaks, the week so far and which days hold',          '#DCEBF7'),
    ('tab_tasks',    '4-tasks.png',    'Room for every task',           'Two columns, in the order you choose',                  '#FBE9CC'),
    ('tab_calendar', '5-calendar.png', 'The month and the day together', 'Tap a date to see everything on it',                   '#D5EEEA'),
]
tabs = [compose(s, 'tablet/' + n, t, sub, bg, **TABLET) for s, n, t, sub, bg in tablet]

# Foldables: Play asks for the unfolded screen at 1:1 and at 4:3, and the folded cover
# screen in portrait at 10:16. Each image is exactly that shape.
SQUARE = dict(size=(2000, 2000), status=66, shot_h=1500, title_y=110, title_size=84, sub_size=46, border=18, radius=40)
square = [
    ('sq_today',    'unfolded-1x1-1-today.png',    'Made for the big screen too', 'Unfold and the day spreads into two panes', '#DDEBD0'),
    ('sq_calendar', 'unfolded-1x1-2-calendar.png', 'Month and day together',      'Everything on a date, without leaving the calendar', '#D5EEEA'),
    ('sq_habits',   'unfolded-1x1-3-habits.png',   'Habits, two across',          'More of the week in view at once', '#DCEBF7'),
]
FOUR_THREE = dict(size=(2400, 1800), status=66, shot_h=1350, title_y=100, title_size=84, sub_size=46, border=18, radius=40)
four_three = [
    ('f43_today',    'unfolded-4x3-1-today.png',    'Your day, side by side',       'The scene and week on the left, the plan on the right', '#DDEBD0'),
    ('f43_habits',   'unfolded-4x3-2-habits.png',   'Habits beside their history',  'Check in on the left, look back on the right', '#DCEBF7'),
    ('f43_calendar', 'unfolded-4x3-3-calendar.png', 'The month and the day together', 'Tap a date to see everything on it', '#D5EEEA'),
]
FOLDED = dict(size=(1200, 1920), status=66, shot_h=1480, title_y=96, title_size=62, sub_size=36, border=14, radius=50)
folded = [
    ('cover_today',  'folded-10x16-1-today.png',  'Your day on the cover screen', 'Everything fits when the phone is folded', '#DDEBD0'),
    ('cover_habits', 'folded-10x16-2-habits.png', 'Check in with one hand',       'Streaks and the week at a glance', '#DCEBF7'),
    ('cover_tasks',  'folded-10x16-3-tasks.png',  'Tasks, wherever you open it',  'The same list, folded or unfolded', '#FBE9CC'),
]
folds = [compose(s, 'foldable/' + n, t, sub, bg, **cfg)
         for cfg, group in ((SQUARE, square), (FOUR_THREE, four_three), (FOLDED, folded))
         for s, n, t, sub, bg in group]

# Chromebooks and desktop windows: Play asks for 16:9.
DESKTOP = dict(size=(1920, 1080), status=36, shot_h=760, title_y=60, title_size=60, sub_size=32, border=12, radius=26)
desktop = [
    ('desk_today',    '1-today.png',    'Your day on the big screen',     'The scene and week on the left, the plan on the right', '#DDEBD0'),
    ('desk_goals',    '2-goals.png',    'Goals open beside the list',     'Pick one and keep the rest in view',                    '#E6DDF6'),
    ('desk_tasks',    '3-tasks.png',    'Room for every task',            'Two columns, in the order you choose',                  '#FBE9CC'),
    ('desk_journal',  '4-journal.png',  'A journal for every day',        'Moods, photos, tags and where you were',                '#F6DCE6'),
    ('desk_calendar', '5-calendar.png', 'The month and the day together', 'Tap a date to see everything on it',                    '#D5EEEA'),
]
desks = [compose(s, 'desktop/' + n, t, sub, bg, **DESKTOP) for s, n, t, sub, bg in desktop]

print('done', len(sheet), len(tabs), len(folds), len(desks))
