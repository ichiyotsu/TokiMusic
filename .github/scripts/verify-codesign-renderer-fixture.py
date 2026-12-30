import sys
from PIL import Image, ImageStat

im = Image.open(sys.argv[1]).convert("RGB")
w, h = im.size
print("fixture", w, h)
def region(x0, x1, y0, y1):
    patch = im.crop((int(w*x0), int(h*y0), int(w*x1), int(h*y1)))
    # R-B contrasts remain visible behind a flat alpha overlay. Real Gaussian
    # mixing must damp the alternating stripe variation without killing their raw source.
    contrasts = [r-b for r,g,b in patch.getdata()]
    mean = sum(contrasts)/len(contrasts)
    sigma = (sum((x-mean)**2 for x in contrasts)/len(contrasts))**0.5
    return sigma, mean, sum(g for r,g,b in patch.getdata())/len(contrasts)
raw = region(.15,.85,.43,.57)
top = region(.20,.80,.048,.065)
bottom = region(.32,.60,.882,.893)
outside_left = region(.02,.08,.91,.94)
outside_right = region(.92,.98,.91,.94)
print("raw",raw,"top",top,"bottom-capsule",bottom,"outside-left",outside_left,"outside-right",outside_right)
assert raw[0] > 180, "fixture body does not show the expected raw checker stripes"
assert top[0] < raw[0] * .70, "top sampled progressive blur did not soften stripes"
assert bottom[0] < raw[0] * .25, "bottom capsule did not strongly blur alternating stripes"
assert abs(top[1]) < 100 and abs(bottom[1]) < 100, "sampling appears to be empty/incorrect"
assert top[2] < 90 and bottom[2] < 190, "flat opaque fallback rather than actual colored source sampling"

# The body remains sharp and un-tinted outside the floating capsule, including
# the lower surrounding space. This fails if a full-width bottom blur returns.
for outside in (outside_left, outside_right):
    assert outside[0] > raw[0] * .85, "bottom surrounding region was blurred"
    assert outside[2] < 15, "bottom surrounding region was tinted"
