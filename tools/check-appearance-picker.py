"""Verify the accent picker without saving changes."""
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

adb, serial = sys.argv[1:3]

def call(*args):
    return subprocess.check_output([adb, '-s', serial, *args])

def tree():
    call('shell', 'uiautomator', 'dump', '/sdcard/magle-color-check.xml')
    return ET.fromstring(call('exec-out', 'cat', '/sdcard/magle-color-check.xml'))

def find(root, key, text):
    return next(n for n in root.iter('node') if n.get(key) == text)

def tap(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
    call('shell', 'input', 'tap', str((x1+x2)//2), str((y1+y2)//2))

root = tree()
assert not any(n.get('content-desc') == '选择主题色' for n in root.iter('node'))
tap(find(root, 'content-desc', '选择强调色'))
root = tree()
find(root, 'text', '选择强调色')
for name in ('自动黑白', '中性灰', '红色', '橙色', '黄色', '绿色', '青色', '蓝色', '靛蓝', '紫色', '粉色', '跟随壁纸'):
    find(root, 'content-desc', name)
for name in ('自动黑白', '红色'):
    tap(find(root, 'content-desc', name))
    root = tree()
    find(root, 'text', name)
tap(find(root, 'text', '取消'))
print('PASS: accent picker')
