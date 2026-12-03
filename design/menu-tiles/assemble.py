import re, sys
src, dst = sys.argv[1], sys.argv[2]
L = open(src, encoding='utf-8').read().split('\n')
def sl(a, b, first=None, last=None):
    part = L[a-1:b]
    if first: assert first in part[0], (a, part[0])
    if last: assert last in part[-1], (b, part[-1])
    return part
def ind(lines, n):
    pad = ' ' * n
    return [pad + x if x.strip() else x for x in lines]
def dedent(lines, n):
    return [x[n:] if x.startswith(' ' * n) else x.lstrip() for x in lines]

who      = sl(27, 54, 'who we are', '</LinearLayout>')
status   = sl(56, 73, '<TextView')
ready    = sl(75, 134, 'is the device ready', '</LinearLayout>')
startb   = sl(136, 181, '<Button', 'colorSecondaryText" />')
autost   = sl(183, 191, '<Switch', 'textSize="14sp" />')
stats    = sl(193, 230, 'your drawing', '</LinearLayout>')
drives   = sl(252, 261, '<ImageView', 'ic_saipen_info" />')
rows     = sl(264, 322, 'the newest drawings', '</HorizontalScrollView>')
alldr    = sl(326, 330, 'SaiPenAllDrawings', '</LinearLayout>')
opentl   = sl(333, 336, 'SaiPenOpenTimelapses', '</LinearLayout>')
opendr   = sl(338, 344, 'SaiPenOpenDrawings', '</LinearLayout>')
brushes  = sl(347, 489, 'brushes and textures', '</LinearLayout>')
licence  = sl(494, 545, '<LinearLayout', '</LinearLayout>')
tl       = sl(547, 654, 'the timelapse is experimental', 'visibility="gone" />')
settings = sl(660, 1270)
cheat    = sl(1273, 1282, 'the cheat sheet again', 'saipen_cheat_link" />')
report   = sl(1284, 1292, 'what to send', 'saipen_report" />')
small    = sl(1294, 1333, 'small print', '</LinearLayout>')
credits  = sl(1335, 1340, '<TextView', 'gravity="center" />')
version  = sl(1342, 1346, '<TextView', 'marginTop="6dp" />')
assert 'SaiPenLicenceCard' in licence[1] and 'SaiPenStart"' in startb[1] and 'SaiPenVersion' in version[1]

# --- the settings card: one piece per setting, split at its top-level dividers
DIV = '            <View style="@style/SaiPenDivider" />'
segs, cur = [], []
for x in settings:
    if x == DIV: segs.append(cur); cur = []
    else: cur.append(x)
segs.append(cur)
names = ['Language', 'Pressure', 'Sharpness', 'Buffer', 'Cores', 'Processors', 'Palm', 'Keys', 'Gestures', 'Home']
assert len(segs) == len(names), len(segs)
seg = {}
for n, s in zip(names, segs):
    t = '\n'.join(s)
    assert 'SaiPen%sRow' % n in t, n
    # the row is a heading now: its title and value, no arrow, no tap
    t = t.replace('<LinearLayout android:id="@+id/SaiPen%sRow" style="@style/SaiPenRow" android:clickable="true" android:focusable="true">' % n,
                  '<LinearLayout android:id="@+id/SaiPen%sRow" style="@style/SaiPenPageHead">' % n)
    t, k = re.subn(r'\n\s*<TextView android:id="@\+id/SaiPen%sArrow" style="@style/SaiPenArrow" />' % n, '', t)
    assert k == 1, n
    # the body is always open on its page (only its own tag's "gone")
    m = re.search(r'android:id="@\+id/SaiPen%sBody"' % n, t)
    tag_end = t.index('>', m.end())
    head, rest = t[:tag_end], t[tag_end:]
    head2, k = re.subn(r'\n\s*android:visibility="gone"', '', head)
    if k == 0:
        head2, k = re.subn(r'\s*android:visibility="gone"\s*/?$', '', head)
        if t[tag_end-1] == '/': pass
    assert k == 1, n
    t = head2 + rest
    if n == 'Language':
        t = re.sub(r'\s*<TextView\s+style="@style/SaiPenLabel"\s+android:layout_marginBottom="4dp"\s+android:text="@string/saipen_section_settings" />', '', t)
        assert 'saipen_section_settings' not in t
    seg[n] = t.split('\n')
# Keys and Gestures bodies close with "/>" in the same tag: check they still parse as self-closing
for n in ('Keys', 'Gestures'):
    j = '\n'.join(seg[n]); assert re.search(r'SaiPen%sBody"[^>]*/>' % n, j), n

def card(lines, extra=''):
    return ['        <LinearLayout style="@style/SaiPenCard"%s>' % extra] + ind(dedent(lines, 12), 12) + ['        </LinearLayout>']
def page(pid, parts):
    out = ['    <LinearLayout android:id="@+id/SaiPenPage%s" style="@style/SaiPenPage">' % pid]
    for p in parts: out += ind(p, 4)
    out.append('    </LinearLayout>')
    return ind(out, 12)

# --- home pieces
TILES = [('Brushes','brushes'),('Timelapse','timelapse'),('Stats','stats'),('Licence','licence'),
         ('Pen','pen'),('Palm','palm'),('Speed','speed'),('Screen','screen'),
         ('Keys','keys'),('Gestures','gestures'),('Language','language'),('More','more')]
tiles = []
for T, t in TILES:
    tiles += ['<LinearLayout android:id="@+id/SaiPenTile%s" style="@style/SaiPenHomeTile">' % T,
              '    <com.winlator.saipen.SquareTile style="@style/SaiPenHomeTileSquare">',
              '        <ImageView style="@style/SaiPenHomeTileIcon" android:src="@drawable/ic_saipen_tile_%s" />' % t,
              '    </com.winlator.saipen.SquareTile>',
              '    <TextView style="@style/SaiPenHomeTileLabel" android:text="@string/saipen_tile_%s" />' % t,
              '</LinearLayout>']

whoV = '\n'.join(who)
whoV = whoV.replace('''                    android:textStyle="bold" />
            </LinearLayout>''', '''                    android:textStyle="bold" />

                <!-- the version, a tap shows What's new again -->
''' + '\n'.join(ind(dedent(version, 8), 16)).replace('android:layout_gravity="center_horizontal"\n', '').replace('android:layout_marginTop="6dp"', 'android:layout_marginTop="0dp"') + '''
            </LinearLayout>''')
assert 'SaiPenVersion' in whoV
whoV = re.sub(r'\n\s*android:layout_gravity="center_horizontal"', '', whoV, count=0) if False else whoV

alld = ['<!-- every drawing, with search and sorting (DrawingsDialog) -->',
        '<LinearLayout android:id="@+id/SaiPenAllDrawings" style="@style/SaiPenActionRow"',
        '    android:layout_width="wrap_content" android:minHeight="40dp"',
        '    android:paddingStart="8dp" android:paddingEnd="4dp">',
        '    <TextView style="@style/SaiPenRowValue" android:textColor="?attr/colorPrimaryText" android:text="@string/saipen_all_drawings" />',
        '    <TextView android:id="@+id/SaiPenAllDrawingsValue" style="@style/SaiPenRowValue" android:layout_marginStart="6dp" />',
        '    <TextView style="@style/SaiPenArrow" />',
        '</LinearLayout>']
assert 'SaiPenAllDrawingsValue' in '\n'.join(alldr)

out = []
w = out.append
w('<?xml version="1.0" encoding="utf-8"?>')
w('''<!-- SAI Pen: the app's only screen (SaiLauncherActivity).
     The start screen is Start, the newest drawings, the readiness bar and
     twelve square buttons (SaiPenPages); each button opens its page over the
     start screen: a panel on the right when the tablet lies sideways, the whole
     screen when it stands. Every setting is the same view with the same id as
     in the one long column before: only where it sits has changed. -->
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/SaiPenRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

<ScrollView
    android:id="@+id/SaiPenHomeScroll"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true">

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content">

    <com.winlator.saipen.MaxWidthLinearLayout
        android:id="@+id/SaiPenContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="center_horizontal"
        android:orientation="vertical"
        android:paddingStart="16dp"
        android:paddingEnd="16dp"
        android:paddingTop="20dp"
        android:paddingBottom="20dp">
''')
w(whoV)
w('')
w('\n'.join(status))
w('')
w('''        <!-- Start beside the drawings when the tablet lies sideways, above
             them when it stands (SaiPenPages.arrange) -->
        <LinearLayout
            android:id="@+id/SaiPenTop"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:orientation="vertical">

            <LinearLayout
                android:id="@+id/SaiPenStartBox"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical">
''')
w('\n'.join(ind(startb, 8)))
w('''            </LinearLayout>

            <LinearLayout
                android:id="@+id/SaiPenDrawingsBox"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="12dp"
                android:orientation="vertical">

                <!-- (i): which drive letter is what in SAI, cards and USB drives too -->
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:gravity="center_vertical"
                    android:orientation="horizontal">

                    <TextView
                        style="@style/SaiPenLabel"
                        android:layout_width="0dp"
                        android:layout_weight="1"
                        android:text="@string/saipen_section_drawings" />
''')
w('\n'.join(ind(drives, 4)))
w('\n'.join(ind(alld, 20)))
w('                </LinearLayout>')
w('')
w('\n'.join(ind(rows, 4)))
w('''            </LinearLayout>
        </LinearLayout>
''')
w('\n'.join(ready))
w('''
        <!-- the twelve buttons, put in rows of 6, 4 or 3 by SaiPenPages.arrange -->
        <LinearLayout
            android:id="@+id/SaiPenTiles"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="14dp"
            android:orientation="vertical">
''')
w('\n'.join(ind(tiles, 12)))
w('''        </LinearLayout>
    </com.winlator.saipen.MaxWidthLinearLayout>
    </FrameLayout>
</ScrollView>

<!-- ===== a page over the start screen ===== -->
<FrameLayout
    android:id="@+id/SaiPenPageHost"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:visibility="gone">

    <View
        android:id="@+id/SaiPenScrim"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="#99000000"
        android:clickable="true" />

    <LinearLayout
        android:id="@+id/SaiPenPanel"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:layout_gravity="end"
        android:background="@color/saipen_screen"
        android:clickable="true"
        android:elevation="8dp"
        android:orientation="vertical">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="64dp"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingStart="12dp"
            android:paddingEnd="16dp">

            <ImageView
                android:id="@+id/SaiPenPageBack"
                android:layout_width="48dp"
                android:layout_height="48dp"
                android:padding="12dp"
                android:background="@drawable/saipen_row"
                android:clickable="true"
                android:focusable="true"
                android:contentDescription="@string/saipen_page_back"
                android:src="@drawable/ic_saipen_back" />

            <ImageView
                android:id="@+id/SaiPenPageIcon"
                android:layout_width="40dp"
                android:layout_height="40dp"
                android:layout_marginStart="8dp"
                android:padding="9dp"
                android:background="@drawable/saipen_tile_inner"
                android:contentDescription="@null" />

            <TextView
                android:id="@+id/SaiPenPageTitle"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:layout_marginStart="12dp"
                android:fontFamily="sans-serif-medium"
                android:maxLines="1"
                android:ellipsize="end"
                android:textColor="?attr/colorPrimaryText"
                android:textSize="20sp" />
        </LinearLayout>

        <View style="@style/SaiPenDivider" />

        <ScrollView
            android:id="@+id/SaiPenPageScroll"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:fillViewport="true">

        <FrameLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content">

        <com.winlator.saipen.MaxWidthLinearLayout
            android:id="@+id/SaiPenPages"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_gravity="center_horizontal"
            android:orientation="vertical"
            android:paddingStart="16dp"
            android:paddingEnd="16dp"
            android:paddingBottom="24dp">
''')
P = []
P += page('Brushes', [dedent(brushes, 0)])
P += page('Timelapse', [card(tl + ['', '            <!-- every drawing\'s timelapse, selected and deleted as All drawings (TimelapsesDialog) -->', '            <View style="@style/SaiPenDivider" android:layout_marginTop="10dp" />'] + opentl)])
P += page('Stats', [stats])
P += page('Licence', [card(licence)])
P += page('Pen', [card(seg['Pressure'])])
P += page('Palm', [card(seg['Palm'])])
P += page('Speed', [card(seg['Cores']), card(seg['Processors'])])
P += page('Screen', [card(seg['Sharpness']), card(seg['Buffer'])])
P += page('Keys', [card(seg['Keys'])])
P += page('Gestures', [card(seg['Gestures'])])
P += page('Language', [card(seg['Language'])])
more_drawings = ['            <TextView',
                 '                style="@style/SaiPenLabel"',
                 '                android:text="@string/saipen_section_drawings" />',
                 '            <TextView',
                 '                style="@style/SaiPenBody"',
                 '                android:text="@string/saipen_drawings_short" />',
                 '            <View style="@style/SaiPenDivider" android:layout_marginTop="10dp" />'] + opendr
more_links = ['        <LinearLayout',
              '            android:layout_width="match_parent"',
              '            android:layout_height="wrap_content"',
              '            android:gravity="center_horizontal"',
              '            android:orientation="vertical">'] + ind(cheat + report + small + credits, 4) + ['        </LinearLayout>']
P += page('More', [card(['            <!-- SAI right away, and what the start screen shows -->'] + ind(dedent(autost, 8), 12) + seg['Home']),
                   card(more_drawings), more_links])
w('\n'.join(P))
w('''        </com.winlator.saipen.MaxWidthLinearLayout>
        </FrameLayout>
        </ScrollView>
    </LinearLayout>
</FrameLayout>
</FrameLayout>''')
text = '\n'.join(out) + '\n'
open(dst, 'w', encoding='utf-8').write(text)

# every id of the old screen is still there, once
old_ids = re.findall(r'@\+id/(\w+)', '\n'.join(L))
new_ids = re.findall(r'@\+id/(\w+)', text)
arrows = {'SaiPen%sArrow' % n for n in names}
missing = [i for i in old_ids if i not in new_ids and i not in arrows]
dups = sorted({i for i in new_ids if new_ids.count(i) > 1})
print('old ids', len(old_ids), 'new ids', len(new_ids), 'missing', missing, 'dups', dups)
# every switch, seekbar, radio group and button of the old screen
for kind in ('Switch', 'SeekBar', 'RadioGroup', 'Button', 'TableLayout', 'PenFeelPad', 'PenFeelCurve'):
    a = len(re.findall(r'<(?:com\.winlator\.saipen\.)?%s\b' % kind, '\n'.join(L)))
    b = len(re.findall(r'<(?:com\.winlator\.saipen\.)?%s\b' % kind, text))
    print(kind, a, b)
for s in sorted(set(re.findall(r'@string/(\w+)', '\n'.join(L))) - set(re.findall(r'@string/(\w+)', text))):
    print('string no longer used:', s)
