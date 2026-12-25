# Artist title artwork

These monochrome title images identify the corresponding recording artist; their
use does not indicate sponsorship or endorsement. The cited source pages mark the
wordmarks as public-domain text logos (some also carry a trademark notice).
The app's transparent PNGs were rasterized from those SVGs, trimmed, and tinted
to match the title ink, without altering the lettering. The light knockout portions of the Oasis artwork
are transparent so that its wordmark stays legible when tinted. Artwork is bundled and
requires no network request. The ordinary artist name is always available to
accessibility services and stays in the floating header.

| Bundled artwork | Source and copyright-status record |
| --- | --- |
| YOASOBI | [Artist site's wordmark, archived on Commons](https://commons.wikimedia.org/wiki/File:Logo_yoasobi.svg) |
| Adele | [Adele / Columbia Records; Commons record](https://commons.wikimedia.org/wiki/File:Adele_logo_2021.svg) |
| Billie Eilish | [From the artist's website; Commons record](https://commons.wikimedia.org/wiki/File:Billie_Eilish_logo.svg) |
| Taylor Swift | [Taylor Swift / UMG; Commons record](https://commons.wikimedia.org/wiki/File:Taylor_Swift_2020_logo.svg) |
| BLACKPINK | [YG Entertainment; Commons record](https://commons.wikimedia.org/wiki/File:Blackpink_logo.svg) |
| Coldplay | [Commons vector artwork and source history](https://commons.wikimedia.org/wiki/File:Coldplay_Logo.svg) |
| Metallica | [Commons wordmark and source history](https://commons.wikimedia.org/wiki/File:Metallica_wordmark.svg) |
| Radiohead | [Radiohead wordmark; Commons record](https://commons.wikimedia.org/wiki/File:Radiohead_wordmark.svg) |
| Linkin Park | [Artist site's 2024 wordmark; Commons record](https://commons.wikimedia.org/wiki/File:Linkin_Park_wordmark_2024.svg) |
| aespa | [SM Entertainment; Commons record](https://commons.wikimedia.org/wiki/File:Logo_of_Aespa_(black).svg) |
| Ariana Grande | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Ariana_Grande_2016_logo.svg) |
| BTS | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:BTS_Wordmark.svg) |
| Daft Punk | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Daft_Punk_logo.svg) |
| ITZY | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Itzy_logo.svg) |
| IVE | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Ive_logo_%28Black%29.svg) |
| LE SSERAFIM | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:LE_SSERAFIM_logo.svg) |
| Muse | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Muse_logo.svg) |
| Oasis | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Oasis_Logo.svg) |
| ONE OK ROCK | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:ONE_OK_ROCK_logo.svg) |
| Perfume | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Perfume_logo_vector.svg) |
| Queen | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Queen_logo.svg) |
| The Killers | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Killerslogo.svg) |
| Twenty One Pilots | [Wordmark and copyright-status record](https://commons.wikimedia.org/wiki/File:Twenty_One_Pilots_wordmark.svg) |

Matching is by normalized **exact** artist name and, where recorded, by that
provider's artist ID. Do not add logos recreated from screenshots, titles from
album/tour covers, or artwork with unverified permissions; the default title
is rendered as an original, themed typographic treatment when there is no
matching artwork, including when the QQ provider is disabled. Latin names use
a heavy italic serif; East Asian names use a condensed, gently oblique display
face; other scripts retain native shaping. The text fits the measured pane
width, wraps in narrow layouts without ellipsis, and respects larger system
font sizes. Bundled artwork retains its intrinsic proportions, uses a larger
bounded title frame, and falls back to text if it would be too small to read.
The same detail title ink is used in light and dark modes. This fallback is
not presented as official artist artwork.


## QQ Music provider artwork

Artist pages for QQ Music first try the verified standalone name artwork
(`SingerNameSpecialDisplay`, type 2) returned by the existing artist-header
request for that exact artist MID. It is loaded on demand from QQ Music's
HTTPS configuration CDN, not rehosted or bundled; it is not the portrait,
header background, or a screenshot crop. The bundled artwork and then the
accessible name in the themed display typeface are fallbacks. There is no
global index or QQ artist whitelist. The title is loaded directly from the header
without waiting for the song and album lists. For a NetEase artist, only an explicit verified cross-provider mapping, or an
exact single QQ search match corroborated by two distinct track titles with
matching durations and singer IDs, can yield the QQ artwork. QQ must be enabled.
Missing, ambiguous, or rejected metadata falls back to the themed title.
