# Explore CC0 source list — build and verification report

Generated: 2026-12-27 20:15 UTC

- Output: `ink-native/app/src/main/assets/explore_cc0.json` — **54 items**
- Script: `ink-native/scripts/explore_sources/build_and_verify.mjs` (Node v24.22.1)

## Counts

| Type | Items |
|---|---|
| Wallpaper | 8 |
| Textile | 8 |
| Print | 8 |
| Poster | 7 |
| Drawing | 8 |
| Ornament | 7 |
| Silhouette | 8 |

| Collection | Items |
|---|---|
| Cooper Hewitt, Smithsonian Design Museum | 39 |
| The Metropolitan Museum of Art | 15 |

## How the list was built

1. **Smithsonian Open Access (Cooper Hewitt, CHNDM)** — CC0 flat graphic objects 800 px+ per side, aspect ratio 0.53–1.9, first CC0 image of each record, fetched at trace size through IDS `deliveryService?id=<idsId>&max=1600` (1600 px JPEG).
   - The public search API `https://api.si.edu/openaccess/api/v1.0/search?api_key=DEMO_KEY&q=...` was probed first. Queries like `wallpaper AND unit_code:CHNDM AND online_media_type:"Images"`, `textile ...`, `print ...`, `drawing ...`, `ornament ...` work, but DEMO_KEY is limited to about 30 requests per hour; it returned HTTP 429 `OVER_RATE_LIMIT` during the build (2026-12-27), so the list was built from the Smithsonian Open Access open data that the OpenAccess GitHub repo points to: `https://smithsonian-open-access.s3-us-west-2.amazonaws.com/metadata/edan/chndm/NN.txt` (line-delimited EDAN JSON, CC0 metadata, files 00–27 read = about 6 300 records).
   - Record filters: `content.descriptiveNonRepeating.metadata_usage.access == "CC0"`, chosen media entry `usage.access == "CC0"`, `unit_code == "CHNDM"`, object type or title matches the type keywords, no non-CC0 object rights.
   - Ranking: descriptive title, square-ish shape, 1000–4000 px source, few media, ornament prints/drawings for Ornament, real textile objects for Textile, at most 2 items per accession family.
   - Record link: `https://www.si.edu/object/<record_ID>` (the public Smithsonian object page).
   - Cooper Hewitt GitHub dataset images were not used.
2. **Le Met Open Access** — `https://collectionapi.metmuseum.org/public/collection/v1.1/search?hasImages=true&isPublicDomain=true&q=silhouette|poster&limit=30&offset=...` (the older `/v1/search` endpoint was retired on 2026-10-01 and answers HTTP 410), then `https://collectionapi.metmuseum.org/public/collection/v1/objects/<objectID>`.
   - Record filters: `isPublicDomain == true`, `primaryImage` is a non-empty https URL, object passes the Silhouette (cut paper, not photographs) or Poster (has "poster" in title/object name/medium, in Prints/Drawings/Posters) rules.
   - Image link: `primaryImage` (redirects to `images2.metmuseum.org`; fetch follows the redirect). Record link: `https://www.metmuseum.org/art/collection/search/<objectID>`.

## Verification

Done by the same script after building (or with `--from-json` on the existing file):

- **CC0 proof re-read per item.** Smithsonian: the exact record line is read again from the downloaded S3 dataset and `metadata_usage.access == "CC0"` plus the chosen media `usage.access == "CC0"` and idsId match are asserted. Met: the object JSON is fetched again and `isPublicDomain === true` plus `primaryImage === imageUrl` is asserted.
- **Image downloaded in full per item.** HTTP status 200, `content-type` starts with `image/`, real magic bytes (JPEG/PNG/GIF/WebP), decodable width and height 600 px+, aspect ratio within 2.4, file size ≤ 6 MB.
- Result: **54 of 54 items verified**, 115 rejected.

- Smithsonian Open Access dataset: read 6307 CHNDM records from 28 S3 bucket files (chndm/00..27.txt); 4315 passed the CC0 + image + shape filters.
- Met Poster: wanted 8, found 7.
- Built 54 candidates: 39 Smithsonian (Cooper Hewitt) + 15 Met.

Not verifiable by script:

- `recordUrl` pages: `www.si.edu/object/...` answers HTTP 403 and `www.metmuseum.org/art/collection/search/...` answers HTTP 429 to non-browser clients (bot protection). Both are the canonical public record URLs for their museum; the record data itself is verified through the APIs/dataset above.
- Image content: the script confirms the image bytes are a real image of the expected type and size, not that the subject matches the title.

## Rejected during the final verification pass

| Reason | Count |
|---|---|
| met: isPublicDomain != true | 90 |
| met: object HTTP xxx | 25 |

Every skipped candidate (Met results checked during the search, plus final verification failures):

- `483207` (met): isPublicDomain != true
- `346991` (met): isPublicDomain != true
- `711046` (met): isPublicDomain != true
- `908266` (met): object HTTP 404
- `396097` (met): isPublicDomain != true
- `846811` (met): object HTTP 404
- `493707` (met): isPublicDomain != true
- `815507` (met): isPublicDomain != true
- `339534` (met): isPublicDomain != true
- `339344` (met): isPublicDomain != true
- `362386` (met): isPublicDomain != true
- `728097` (met): isPublicDomain != true
- `728057` (met): isPublicDomain != true
- `728096` (met): isPublicDomain != true
- `929100` (met): object HTTP 404
- `853643` (met): isPublicDomain != true
- `852899` (met): isPublicDomain != true
- `339532` (met): isPublicDomain != true
- `347073` (met): isPublicDomain != true
- `902986` (met): object HTTP 404
- `936273` (met): object HTTP 404
- `729893` (met): isPublicDomain != true
- `280320` (met): object HTTP 404
- `280321` (met): object HTTP 404
- `729939` (met): isPublicDomain != true
- `280328` (met): object HTTP 404
- `280322` (met): object HTTP 404
- `280323` (met): object HTTP 404
- `936319` (met): isPublicDomain != true
- `339549` (met): isPublicDomain != true
- `339346` (met): isPublicDomain != true
- `346993` (met): isPublicDomain != true
- `339032` (met): isPublicDomain != true
- `339347` (met): isPublicDomain != true
- `339545` (met): isPublicDomain != true
- `339541` (met): isPublicDomain != true
- `339348` (met): isPublicDomain != true
- `280329` (met): object HTTP 404
- `744628` (met): isPublicDomain != true
- `838996` (met): isPublicDomain != true
- `339537` (met): isPublicDomain != true
- `339349` (met): isPublicDomain != true
- `362495` (met): isPublicDomain != true
- `280326` (met): object HTTP 404
- `746781` (met): isPublicDomain != true
- `265548` (met): isPublicDomain != true
- `643317` (met): isPublicDomain != true
- `282574` (met): isPublicDomain != true
- `904179` (met): isPublicDomain != true
- `482498` (met): isPublicDomain != true
- `853637` (met): isPublicDomain != true
- `459523` (met): isPublicDomain != true
- `835204` (met): isPublicDomain != true
- `362666` (met): isPublicDomain != true
- `433547` (met): isPublicDomain != true
- `339036` (met): isPublicDomain != true
- `280315` (met): object HTTP 404
- `853642` (met): isPublicDomain != true
- `853659` (met): isPublicDomain != true
- `746780` (met): isPublicDomain != true
- `282623` (met): isPublicDomain != true
- `339546` (met): isPublicDomain != true
- `339550` (met): isPublicDomain != true
- `280318` (met): object HTTP 404
- `280319` (met): object HTTP 404
- `853621` (met): isPublicDomain != true
- `339538` (met): isPublicDomain != true
- `339542` (met): isPublicDomain != true
- `339194` (met): isPublicDomain != true
- `746807` (met): isPublicDomain != true
- `907093` (met): object HTTP 404
- `853640` (met): isPublicDomain != true
- `280308` (met): object HTTP 404
- `280327` (met): object HTTP 404
- `280309` (met): object HTTP 404
- `280311` (met): object HTTP 404
- `280312` (met): object HTTP 404
- `280310` (met): object HTTP 404
- `746809` (met): isPublicDomain != true
- `853633` (met): isPublicDomain != true
- `746405` (met): isPublicDomain != true
- `813840` (met): isPublicDomain != true
- `853641` (met): isPublicDomain != true
- `935848` (met): isPublicDomain != true
- `853639` (met): isPublicDomain != true
- `715022` (met): isPublicDomain != true
- `421621` (met): object HTTP 404
- `899151` (met): isPublicDomain != true
- `421613` (met): object HTTP 404
- `936340` (met): isPublicDomain != true
- `695264` (met): isPublicDomain != true
- `936328` (met): isPublicDomain != true
- `746746` (met): isPublicDomain != true
- `336071` (met): isPublicDomain != true
- `746804` (met): isPublicDomain != true
- `853636` (met): isPublicDomain != true
- `853624` (met): isPublicDomain != true
- `376029` (met): isPublicDomain != true
- `853660` (met): isPublicDomain != true
- `936318` (met): isPublicDomain != true
- `746782` (met): isPublicDomain != true
- `746786` (met): isPublicDomain != true
- `746754` (met): isPublicDomain != true
- `936291` (met): isPublicDomain != true
- `734708` (met): isPublicDomain != true
- `936311` (met): isPublicDomain != true
- `729559` (met): isPublicDomain != true
- `746775` (met): isPublicDomain != true
- `346989` (met): isPublicDomain != true
- `346968` (met): isPublicDomain != true
- `656921` (met): isPublicDomain != true
- `339270` (met): isPublicDomain != true
- `745857` (met): isPublicDomain != true
- `435250` (met): isPublicDomain != true
- `307403` (met): object HTTP 404

## Verified items

| # | Type | Title | Date | Collection | Image (WxH, size) |
|---|---|---|---|---|---|
| 1 | Wallpaper | Ceiling paper | 1890–1900 | Cooper Hewitt, Smithsonian Design Museum | 1600x1262 jpeg 150 KB |
| 2 | Wallpaper | Sidewall - fragment | 1890–1900 | Cooper Hewitt, Smithsonian Design Museum | 1158x1600 jpeg 194 KB |
| 3 | Wallpaper | Wallpaper Invoice for the firm of Arthur et Robert | 1793 | Cooper Hewitt, Smithsonian Design Museum | 1182x1600 jpeg 257 KB |
| 4 | Wallpaper | Sidewall - fragment | ca. 1900 | Cooper Hewitt, Smithsonian Design Museum | 1075x1600 jpeg 179 KB |
| 5 | Wallpaper | Sidewall sample | 1880–90 | Cooper Hewitt, Smithsonian Design Museum | 1600x1588 jpeg 395 KB |
| 6 | Wallpaper | Ceiling paper | 1875–1900 | Cooper Hewitt, Smithsonian Design Museum | 1441x1600 jpeg 372 KB |
| 7 | Wallpaper | Sidewall - fragment | 1825–35 | Cooper Hewitt, Smithsonian Design Museum | 1600x1046 jpeg 258 KB |
| 8 | Wallpaper | Sidewall - sample | 1906–08 | Cooper Hewitt, Smithsonian Design Museum | 1219x1600 jpeg 186 KB |
| 9 | Textile | Bobbin Lace 3 | 17th century | Cooper Hewitt, Smithsonian Design Museum | 1600x1097 jpeg 571 KB |
| 10 | Textile | Woodblock Trial Proof for a Printed Textile | 1790–1800 | Cooper Hewitt, Smithsonian Design Museum | 1600x1502 jpeg 381 KB |
| 11 | Textile | Wool Embroidery Design (Berlin Wool Works) | ca. 1860 | Cooper Hewitt, Smithsonian Design Museum | 1169x1600 jpeg 372 KB |
| 12 | Textile | Cartoon for a Woven Carpet | ca. 1848 | Cooper Hewitt, Smithsonian Design Museum | 1159x1599 jpeg 311 KB |
| 13 | Textile | Floral design for printed textiles | 1800–1818 | Cooper Hewitt, Smithsonian Design Museum | 1600x1545 jpeg 188 KB |
| 14 | Textile | Stevengraph, "The Final Spurt" | 1885–1895 | Cooper Hewitt, Smithsonian Design Museum | 1600x1073 jpeg 261 KB |
| 15 | Textile | Geometric Pattern Imitating Warp Ikat (Kasuri) | mid 18th - early 19th century | Cooper Hewitt, Smithsonian Design Museum | 1600x1055 jpeg 339 KB |
| 16 | Textile | Muchoirs D’instruction Militaire | 1874 | Cooper Hewitt, Smithsonian Design Museum | 1600x1423 jpeg 391 KB |
| 17 | Print | The Virgin Crowned by an Angel | 1520 | Cooper Hewitt, Smithsonian Design Museum | 879x1186 jpeg 224 KB |
| 18 | Print | Crowning of Thorns, illustration from "The Passion" | ca. 1509 | Cooper Hewitt, Smithsonian Design Museum | 1121x1600 jpeg 502 KB |
| 19 | Print | Portrait of Gustave Guillaumet | ca. 1880 | Cooper Hewitt, Smithsonian Design Museum | 1216x1600 jpeg 104 KB |
| 20 | Print | Adsumto Puero Ejusq Matre Fuge in Aegyptum | 1721-1788 | Cooper Hewitt, Smithsonian Design Museum | 1600x1224 jpeg 364 KB |
| 21 | Print | Vüe de Merenbourg de Coté du Jardin | 1730-1750 | Cooper Hewitt, Smithsonian Design Museum | 1600x1294 jpeg 452 KB |
| 22 | Print | Pitt, Earl of Chatham, Coat of Arms | 1736 | Cooper Hewitt, Smithsonian Design Museum | 1129x1600 jpeg 330 KB |
| 23 | Print | Portrait of Daniele Chodoiecki, Frontispiece for "Neue Bibliotheh der  | 1779–1780 | Cooper Hewitt, Smithsonian Design Museum | 1222x1600 jpeg 277 KB |
| 24 | Print | Ceiling, from "Nouveaux Ornemens ou Plaffons" | ca. 1660 | Cooper Hewitt, Smithsonian Design Museum | 1150x1600 jpeg 597 KB |
| 25 | Poster | Salon des Cent: Exposition Internationale d'affiches | 1895 | The Metropolitan Museum of Art | 2626x3785 jpeg 2728 KB |
| 26 | Poster | Elles (poster for 1896 exhibition at La Plume) | 1896 | The Metropolitan Museum of Art | 2968x3795 jpeg 3178 KB |
| 27 | Poster | Design for the poster and cover for "The Raven" by Edgar Allan Poe | 1875 | The Metropolitan Museum of Art | 3171x3619 jpeg 2620 KB |
| 28 | Poster | The Sign Poster | 1742 | The Metropolitan Museum of Art | 2838x3543 jpeg 4303 KB |
| 29 | Poster | Poster for Raynaud Frères | 1841 | The Metropolitan Museum of Art | 1902x1410 jpeg 2293 KB |
| 30 | Poster | Poster for The Yellow Book, Volume IV | January 1895 | The Metropolitan Museum of Art | 2835x3734 jpeg 3357 KB |
| 31 | Poster | Poster for a performance by Henri Huerta | 1871 | The Metropolitan Museum of Art | 3328x4000 jpeg 4375 KB |
| 32 | Drawing | A peasant woman from the neighborhood of Rome | 1848 | Cooper Hewitt, Smithsonian Design Museum | 1168x1600 jpeg 188 KB |
| 33 | Drawing | Carved side-chair with needlepoint cover upholstery | ca. 1885 | Cooper Hewitt, Smithsonian Design Museum | 1070x1600 jpeg 324 KB |
| 34 | Drawing | Marriage of the Virgin [left]; Marriage Feast at Cana [right] | 1589 or before | Cooper Hewitt, Smithsonian Design Museum | 1231x947 jpeg 183 KB |
| 35 | Drawing | Study for a woman, “Vintage Festival,” Mendelssohn Glee Club, New York | 1895–1898 | Cooper Hewitt, Smithsonian Design Museum | 1563x1600 jpeg 202 KB |
| 36 | Drawing | One of Sixteen Scenes of the Death and Burial of a Man | 19th century | Cooper Hewitt, Smithsonian Design Museum | 1600x1042 jpeg 209 KB |
| 37 | Drawing | A cabinet-maker's workshop from Diderot's Encyclopedie | 1755 | Cooper Hewitt, Smithsonian Design Museum | 1600x1179 jpeg 252 KB |
| 38 | Drawing | Stretcher Bearers Carrying a Soldier | ca. 1862 | Cooper Hewitt, Smithsonian Design Museum | 1600x1187 jpeg 229 KB |
| 39 | Drawing | Three Men at a Sheep Shearing | ca. 1875 | Cooper Hewitt, Smithsonian Design Museum | 1600x1402 jpeg 336 KB |
| 40 | Ornament | Trophy with Symbols of the Virtues | 1830–1850 | Cooper Hewitt, Smithsonian Design Museum | 1351x1600 jpeg 360 KB |
| 41 | Ornament | Design for Trophy with Military Attributes | 1770 | Cooper Hewitt, Smithsonian Design Museum | 1600x1060 jpeg 245 KB |
| 42 | Ornament | Coat of Arms of the Grand Duke of Tuscany: Ornament with a Lion Mask,  | 1646 | Cooper Hewitt, Smithsonian Design Museum | 1221x1600 jpeg 394 KB |
| 43 | Ornament | Nouvelle suite de cahiers arabesques chinois a l'usage des dessinateur | 1790–1799 | Cooper Hewitt, Smithsonian Design Museum | 1079x1600 jpeg 348 KB |
| 44 | Ornament | Plate from Frises pour les architraves, cornices, et autres ornements  | ca. 1660 | Cooper Hewitt, Smithsonian Design Museum | 1100x1600 jpeg 544 KB |
| 45 | Ornament | Escutcheon, Probably a Design for a Title Page | 1850–1880 | Cooper Hewitt, Smithsonian Design Museum | 1084x1600 jpeg 332 KB |
| 46 | Ornament | One of a set of designs for a title page and decoration of a horizonta | 1675–1700 | Cooper Hewitt, Smithsonian Design Museum | 1600x1170 jpeg 368 KB |
| 47 | Silhouette | Silhouette of Graf Coreth | 1784–1834 | The Metropolitan Museum of Art | 2302x3505 jpeg 3165 KB |
| 48 | Silhouette | Silhouette of Gräfin Coreth | 1784–1834 | The Metropolitan Museum of Art | 2377x3545 jpeg 3266 KB |
| 49 | Silhouette | Silhouette of Gräfin Ferrari | 1784–1834 | The Metropolitan Museum of Art | 2359x3520 jpeg 3246 KB |
| 50 | Silhouette | Silhouette of Graf Ferrari | 1784–1834 | The Metropolitan Museum of Art | 2362x3543 jpeg 3241 KB |
| 51 | Silhouette | Silhouette of Graf Lodroni | 1784–1834 | The Metropolitan Museum of Art | 2385x3579 jpeg 3259 KB |
| 52 | Silhouette | Silhouette of Gräfin Lodroni | 1784–1834 | The Metropolitan Museum of Art | 2257x3515 jpeg 3142 KB |
| 53 | Silhouette | Silhouette of Trapp, Stiftsfräulein | 1784–1834 | The Metropolitan Museum of Art | 2293x3533 jpeg 3262 KB |
| 54 | Silhouette | Silhouette of Miss Donath | 1877 | The Metropolitan Museum of Art | 2077x3074 jpeg 1346 KB |

## Example links

- Wallpaper: record https://www.si.edu/object/chndm_1939-33-32 → image https://ids.si.edu/ids/deliveryService?id=CHSDM-B238AE2CE9232-000001&max=1600
- Textile: record https://www.si.edu/object/chndm_1897-8-203 → image https://ids.si.edu/ids/deliveryService?id=CHSDM-DC858D30F7CB2-000001&max=1600
- Print: record https://www.si.edu/object/chndm_1906-31-5 → image https://ids.si.edu/ids/deliveryService?id=CHSDM-041CC11943FF2-000001&max=1600
- Poster: record https://www.metmuseum.org/art/collection/search/336397 → image https://images.metmuseum.org/CRDImages/dp/original/DP820728.jpg
- Drawing: record https://www.si.edu/object/chndm_1911-28-112 → image https://ids.si.edu/ids/deliveryService?id=CHSDM-25AC2B8788F62-000001&max=1600
- Ornament: record https://www.si.edu/object/chndm_1914-21-15 → image https://ids.si.edu/ids/deliveryService?id=CHSDM-73D5B53ADF8A2-000001&max=1600
- Silhouette: record https://www.metmuseum.org/art/collection/search/826009 → image https://images.metmuseum.org/CRDImages/dp/original/DP887335.jpg

Re-run: `node ink-native/scripts/explore_sources/build_and_verify.mjs` (rebuilds from source) or `node ink-native/scripts/explore_sources/build_and_verify.mjs --from-json` (verifies the existing JSON).
