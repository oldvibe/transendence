# Data accuracy audit

Date: 2026-12-15. Scope: every catalog row created by the migrations (V3, V5, V7, V28) and the
city photos. The old values below are the ones shown before migration V30.

## Result in numbers

| Measure | Count |
|---|---|
| Catalog rows inspected (6 cities, 30 hotels, 30 restaurants, 24 places, 18 transport, 12 matches) | 120 |
| Old hotels, restaurants, places and transport rows that are real and were corrected with the same id | 46 |
| Old rows with no evidence, now hidden (not deleted) | 56 |
| New sourced rows | 66 |
| Rows now shown: hotels / restaurants / places / transport | 38 / 34 / 30 / 10 |
| Hotels or restaurants where every field is verified | 0 (no source for price and rating) |
| Invented prices and ratings removed | 30 hotel prices, 30 restaurant price levels, 60 ratings |
| Old positions moved by more than 100 m | 35 of 38 corrected rows that have a position, plus 6 stadium positions |
| Duplicates found | 0 (same city and same name) |
| Wrong or doubtful city photos removed | 6 |
| Fixtures labelled as samples | 12 |

## Root causes

1. **R1, invented seed.** `V3__seed_demo_data.sql` was written as illustration. Names, positions, prices, ratings, stars and distances had no source. All ratings had a `rating_count` of 0.
2. **R2, name copied into the address.** V7 filled `address` with the name of the hotel or restaurant.
3. **R3, city centre used as the stadium.** The pages used `cities.lat/lon` (city centre) for the stadium marker and link.
4. **R4, text written for effect.** Translations repeated claims such as "biggest stadium of the tournament".
5. **R5, photos without origin.** Files were added with no author, licence or check of what they show.

## Cities and stadiums

| ID | Entity | City | Incorrect information | Root cause | Correct information | Source | Verification status |
|---|---|---|---|---|---|---|---|
| `…101000100000` | Grand Stade Hassan II | Casablanca | Grand Stade de Casablanca; 115,000 shown as a fact; marker 31.5 km from the stadium | R1, R3 | 33.678196, -7.273658; capacity 115,000 planned; under construction | https://en.wikipedia.org/wiki/Hassan_II_Stadium , https://www.openstreetmap.org/way/1428536143 | PROVISIONAL |
| `…102000100000` | Prince Moulay Abdellah Stadium | Rabat | Position only; marker 8.1 km from the stadium | R1, R3 | 33.959861, -6.889111; capacity 68,700; open | https://en.wikipedia.org/wiki/Prince_Moulay_Abdellah_Stadium | CONFLICTING SOURCES (68,095 / 68,700 / 69,500) |
| `…103000100000` | Grand Stade de Marrakech | Marrakech | Capacity 45,000; marker 8.6 km from the stadium | R1, R3 | 31.707010, -7.980396; capacity 45,240; open | https://en.wikipedia.org/wiki/Marrakesh_Stadium , https://www.openstreetmap.org/way/387508076 | PARTIALLY VERIFIED |
| `…104000100000` | Fez Sports Complex | Fes | Stade de Fes; capacity 45,000; marker 4.4 km from the stadium | R1, R3 | 34.002638, -4.970113; capacity not shown; open | https://en.wikipedia.org/wiki/Fez_Stadium , https://www.openstreetmap.org/way/1497653777 | CONFLICTING SOURCES (about 35,000 / 45,000) |
| `…105000100000` | Grand Stade de Tanger (Ibn Batouta) | Tangier | Ibn Battuta Stadium; marker 3.0 km from the stadium | R1, R3 | 35.741143, -5.858542; capacity 75,000; open | https://en.wikipedia.org/wiki/Ibn_Batouta_Stadium , https://www.openstreetmap.org/way/611766030 | CONFLICTING SOURCES (75,000 / 75,500) |
| `…106000100000` | Grand Stade d'Agadir (Adrar) | Agadir | Capacity 45,000; marker 5.6 km from the stadium | R1, R3 | 30.427520, -9.540181; capacity 43,500; open | https://medias24.com/2025/11/25/guide-can-2025-agadir-1580767/ , https://www.openstreetmap.org/way/91645660 | CONFLICTING SOURCES (43,500 / 45,480) |

## Rows corrected with the same id

| ID | Entity | City | Incorrect information | Root cause | Correct information | Source | Verification status |
|---|---|---|---|---|---|---|---|
| `…320002000000` | Hotel | Rabat | position wrong by 0.3 km; invented price 1650.00 MAD and rating 4.70 | R1, R2 | Riad Kalaa; 34.027892, -6.837525 | https://www.openstreetmap.org/relation/13446747 | PARTIALLY VERIFIED |
| `…320005000000` | Hotel | Rabat | position wrong by 0.4 km; name "Hotel La Tour Hassan Palace"; invented price 2100.00 MAD and rating 4.60 | R1, R2 | La Tour Hassan Palace; 34.019635, -6.829844 | https://www.openstreetmap.org/node/527903393 | PARTIALLY VERIFIED |
| `…330002000000` | Hotel | Marrakech | position wrong by 0.5 km; invented price 1900.00 MAD and rating 4.80 | R1, R2 | Riad Yasmine; 31.635697, -7.989585 | https://www.openstreetmap.org/node/4216195489 | PARTIALLY VERIFIED |
| `…340001000000` | Hotel | Fes | position wrong by 2.4 km; invented price 2200.00 MAD and rating 4.70 | R1, R2 | Palais Faraj; 34.057496, -4.976090 | https://www.openstreetmap.org/node/2952695752 | PARTIALLY VERIFIED |
| `…340002000000` | Hotel | Fes | position wrong by 4.0 km; invented price 1450.00 MAD and rating 4.50 | R1, R2 | Riad Le Calife; 34.059916, -4.970949 | https://www.openstreetmap.org/node/5526568419 | PARTIALLY VERIFIED |
| `…340005000000` | Hotel | Fes | position wrong by 5.3 km; name "Hotel Zalagh Parc"; invented price 830.00 MAD and rating 4.20 | R1, R2 | Hôtel Zalagh Parc Palace; 34.052244, -5.032349 | https://www.openstreetmap.org/node/2139294873 | PARTIALLY VERIFIED |
| `…350001000000` | Hotel | Tangier | position wrong by 2.7 km; invented price 900.00 MAD and rating 4.30 | R1, R2 | Hotel Continental; 35.787519, -5.809523 | https://www.openstreetmap.org/way/359101160 | PARTIALLY VERIFIED |
| `…350004000000` | Hotel | Tangier | position wrong by 7.0 km; name "Kasbah Hostel"; invented price 220.00 MAD and rating 3.90 | R1, R2 | Tangier Kasbah Hostel; 35.787859, -5.812366 | https://www.openstreetmap.org/node/4728602652 | PARTIALLY VERIFIED |
| `…360002000000` | Hotel | Agadir | position wrong by 4.8 km; invented price 1250.00 MAD and rating 4.50 | R1, R2 | Riad Villa Blanche; 30.389913, -9.594137 | https://www.openstreetmap.org/node/5613719175 | PARTIALLY VERIFIED |
| `…360003000000` | Hotel | Agadir | position wrong by 1.2 km; name "Founty Beach Apartments"; invented price 760.00 MAD and rating 4.20 | R1, R2 | Appart Hôtel Founty Beach; 30.401724, -9.588938 | https://www.openstreetmap.org/way/473881121 | PARTIALLY VERIFIED |
| `…410001000000` | Restaurant | Casablanca | position wrong by 2.4 km; invented rating 4.50 | R1, R2 | Dar Dada; 33.604140, -7.621635 | https://www.openstreetmap.org/node/13006104534 | PARTIALLY VERIFIED |
| `…410002000000` | Restaurant | Casablanca | position wrong by 5.2 km; invented rating 4.60 | R1, R2 | Le Cabestan; 33.608026, -7.655330 | https://www.openstreetmap.org/node/2429583956 | PARTIALLY VERIFIED |
| `…410004000000` | Restaurant | Casablanca | position wrong by 4.8 km; name "Al Mounia"; invented rating 4.40 | R1, R2 | Al-Mounia; 33.590922, -7.616441 | https://www.openstreetmap.org/node/4497659489 | PARTIALLY VERIFIED |
| `…410005000000` | Restaurant | Casablanca | position wrong by 2.0 km; invented rating 4.00 | R1, R2 | La Bavaroise; 33.595213, -7.611326 | https://www.openstreetmap.org/node/4265807606 | PARTIALLY VERIFIED |
| `…420001000000` | Restaurant | Rabat | position wrong by 0.4 km; invented rating 4.40 | R1, R2 | Dar Zaki; 34.026728, -6.833920 | https://www.openstreetmap.org/node/5890468189 | PARTIALLY VERIFIED |
| `…420004000000` | Restaurant | Rabat | position wrong by 0.9 km; name "Yamal Al Sham"; invented rating 4.30 | R1, R2 | Yamal Acham; 34.002465, -6.850923 | https://www.openstreetmap.org/node/8308461617 | PARTIALLY VERIFIED |
| `…430001000000` | Restaurant | Marrakech | position wrong by 1.1 km; invented rating 4.70 | R1, R2 | Dar Yacout; 31.636567, -7.993480 | https://www.openstreetmap.org/node/2779132642 | PARTIALLY VERIFIED |
| `…430002000000` | Restaurant | Marrakech | position wrong by 1.8 km; name "Cafe Clock"; invented rating 4.30 | R1, R2 | Café Clock; 31.613028, -7.987289 | https://www.openstreetmap.org/node/4312385398 | PARTIALLY VERIFIED |
| `…440004000000` | Restaurant | Fes | position wrong by 4.5 km; name "Ruined Garden"; invented rating 4.50 | R1, R2 | The Ruined Garden; 34.062095, -4.977465 | https://www.openstreetmap.org/node/4821411021 | PARTIALLY VERIFIED |
| `…450001000000` | Restaurant | Tangier | position wrong by 0.8 km; invented rating 4.60 | R1, R2 | Le Saveur du Poisson; 35.782555, -5.812568 | https://www.openstreetmap.org/node/2572753135 | PARTIALLY VERIFIED |
| `…450004000000` | Restaurant | Tangier | position wrong by 3.0 km; invented rating 4.40 | R1, R2 | Dar Naji; 35.771716, -5.805450 | https://www.openstreetmap.org/node/6440969086 | PARTIALLY VERIFIED |
| `…450005000000` | Restaurant | Tangier | position wrong by 5.2 km; invented rating 4.30 | R1, R2 | El Tangerino; 35.777272, -5.798929 | https://www.openstreetmap.org/node/5043719221 | PARTIALLY VERIFIED |
| `…460001000000` | Restaurant | Agadir | position wrong by 0.5 km; name "Le Dome"; invented rating 4.50 | R1, R2 | Le Dôme; 30.421178, -9.600233 | https://www.openstreetmap.org/node/1871532422 | PARTIALLY VERIFIED |
| `…510001000000` | Transport | Casablanca | unsourced fare 25.00 MAD | R1 | Casablanca Tramway T1; fare 8.00 MAD | https://plansdumetro.com/casablanca/tickets/ | PARTIALLY VERIFIED |
| `…510003000000` | Transport | Casablanca | unsourced fare 90.00 MAD | R1 | Petit taxi Casablanca | https://en.wikipedia.org/wiki/Taxis_of_Morocco | PARTIALLY VERIFIED |
| `…520001000000` | Transport | Rabat | name "Rabat-Sale Tramway T2"; unsourced fare 25.00 MAD | R1 | Rabat-Salé Tramway Line 2; fare 7.00 MAD | https://lematin.ma/regions/hausse-des-tarifs-du-tramway-rabat-sale-a-partir-du-1er-juillet/287876 | PARTIALLY VERIFIED |
| `…520003000000` | Transport | Rabat | unsourced fare 70.00 MAD | R1 | Petit taxi Rabat | https://en.wikipedia.org/wiki/Taxis_of_Morocco | PARTIALLY VERIFIED |
| `…530002000000` | Transport | Marrakech | unsourced fare 60.00 MAD | R1 | Petit taxi Marrakech | https://en.wikipedia.org/wiki/Taxis_of_Morocco | PARTIALLY VERIFIED |
| `…540002000000` | Transport | Fes | name "Petit taxi Fes"; unsourced fare 55.00 MAD | R1 | Petit taxi Fez | https://en.wikipedia.org/wiki/Taxis_of_Morocco | PARTIALLY VERIFIED |
| `…550001000000` | Transport | Tangier | position wrong by 4.6 km; name "Al Boraq shuttle link"; unsourced fare 80.00 MAD | R1 | Al Boraq high-speed train; 35.770070, -5.785003 | https://en.wikipedia.org/wiki/Al_Boraq | PARTIALLY VERIFIED |
| `…550003000000` | Transport | Tangier | name "Petit taxi Tanger"; unsourced fare 65.00 MAD | R1 | Petit taxi Tangier | https://www.moroccoworldnews.com/2021/07/56929/moroccos-many-modes-of-transportation-and-how-to-use-them-like-a-native/ | PARTIALLY VERIFIED |
| `…560002000000` | Transport | Agadir | unsourced fare 80.00 MAD | R1 | Grand taxi Agadir | https://en.wikipedia.org/wiki/Taxis_of_Morocco | PARTIALLY VERIFIED |
| `…610001000000` | Place | Casablanca | description only | R1 | Hassan II Mosque; 33.608227, -7.632399 | https://www.openstreetmap.org/relation/6002963 | PARTIALLY VERIFIED |
| `…610004000000` | Place | Casablanca | position wrong by 1.5 km; name "Casa Voyageurs Station" | R1 | Casa-Voyageurs Station; 33.590357, -7.589664 | https://www.openstreetmap.org/node/7055155496 | PARTIALLY VERIFIED |
| `…620001000000` | Place | Rabat | position wrong by 1.7 km | R1 | Hassan Tower; 34.024135, -6.822788 | https://www.openstreetmap.org/way/253426261 | PARTIALLY VERIFIED |
| `…620004000000` | Place | Rabat | position wrong by 1.5 km; name "Rabat Agdal Station" | R1 | Rabat-Agdal Station; 34.001070, -6.857540 | https://www.openstreetmap.org/way/449071760 | PARTIALLY VERIFIED |
| `…630001000000` | Place | Marrakech | description only | R1 | Jemaa el-Fnaa; 31.625850, -7.989239 | https://www.openstreetmap.org/way/1132585098 | PARTIALLY VERIFIED |
| `…630002000000` | Place | Marrakech | description only | R1 | Jardin Majorelle; 31.641368, -8.002916 | https://www.openstreetmap.org/way/41922120 | PARTIALLY VERIFIED |
| `…630004000000` | Place | Marrakech | position wrong by 0.7 km | R1 | Marrakech Railway Station; 31.630429, -8.017673 | https://www.openstreetmap.org/node/1245964366 | PARTIALLY VERIFIED |
| `…640001000000` | Place | Fes | position wrong by 3.3 km | R1 | Chouara Tannery; 34.065918, -4.970992 | https://www.openstreetmap.org/way/123115443 | PARTIALLY VERIFIED |
| `…640002000000` | Place | Fes | position wrong by 3.2 km | R1 | Bou Inania Madrasa; 34.062251, -4.982693 | https://www.openstreetmap.org/node/13727084754 | PARTIALLY VERIFIED |
| `…640004000000` | Place | Fes | position wrong by 3.2 km; name "Fes Railway Station" | R1 | Fez Railway Station; 34.047243, -5.005276 | https://www.openstreetmap.org/way/535025035 | PARTIALLY VERIFIED |
| `…650001000000` | Place | Tangier | position wrong by 7.1 km | R1 | Kasbah Museum; 35.788326, -5.812540 | https://www.openstreetmap.org/node/8851322561 | PARTIALLY VERIFIED |
| `…650004000000` | Place | Tangier | position wrong by 4.5 km; name "Tanger Ville Station" | R1 | Tanger-Ville Station; 35.770070, -5.785003 | https://www.openstreetmap.org/node/12167273499 | PARTIALLY VERIFIED |
| `…660001000000` | Place | Agadir | position wrong by 2.6 km; name "Agadir Oufella Kasbah" | R1 | Kasbah of Agadir Oufella; 30.429740, -9.624762 | https://www.openstreetmap.org/node/2159594484 | PARTIALLY VERIFIED |
| `…660004000000` | Place | Agadir | position wrong by 2.8 km; name "Agadir Bus Hub" | R1 | Agadir Bus Station; 30.416450, -9.565688 | https://www.openstreetmap.org/way/135885006 | PARTIALLY VERIFIED |

## Rows hidden because nothing confirms them

They keep their id, so a trip that already saved one still shows it.

| ID | Entity | City | Incorrect information | Root cause | Correct information | Source | Verification status |
|---|---|---|---|---|---|---|---|
| `…310001000000` | Hotel | Casablanca | Hotel Atlas Al Manzah: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…310002000000` | Hotel | Casablanca | Riad Dar Oum: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…310003000000` | Hotel | Casablanca | Casa Marina Suites: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…310004000000` | Hotel | Casablanca | Anfa Backpackers: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…310005000000` | Hotel | Casablanca | Grand Hotel Casablanca: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…320001000000` | Hotel | Rabat | Hotel Rabat Serail: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…320003000000` | Hotel | Rabat | Agdal Comfort Apartments: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…320004000000` | Hotel | Rabat | Rabat Youth House: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…330001000000` | Hotel | Marrakech | Hotel La Kasbah: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…330003000000` | Hotel | Marrakech | Medina Loft Apartments: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…330004000000` | Hotel | Marrakech | Atlas Backpackers House: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…330005000000` | Hotel | Marrakech | Palm Garden Resort: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…340003000000` | Hotel | Fes | Fes Medina Apartments: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…340004000000` | Hotel | Fes | Bab Boujloud Hostel: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…350002000000` | Hotel | Tangier | Riad Dar Tanjong: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…350003000000` | Hotel | Tangier | Malabata Marina Apartments: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…350005000000` | Hotel | Tangier | Grand Hotel de Tanger: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…360001000000` | Hotel | Agadir | Bay Palace Hotel: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…360004000000` | Hotel | Agadir | Surf House Hostel: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…360005000000` | Hotel | Agadir | Atlantic View Hotel: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…410003000000` | Restaurant | Casablanca | Snack Rachidi: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…420002000000` | Restaurant | Rabat | Le Petit Comptoir: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…420003000000` | Restaurant | Rabat | Snack Al Baraka: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…420005000000` | Restaurant | Rabat | Dinar Burger: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…430003000000` | Restaurant | Marrakech | Snack Zitoun: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…430004000000` | Restaurant | Marrakech | Le Tanjia: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…430005000000` | Restaurant | Marrakech | Mamma Roma: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…440001000000` | Restaurant | Fes | Dar Roumana: Guest house, not a restaurant in this form. | R1 | Hidden | None found | UNVERIFIED |
| `…440002000000` | Restaurant | Fes | Cafe Nur: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…440003000000` | Restaurant | Fes | Snack Batha: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…440005000000` | Restaurant | Fes | Villa Merveille: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…450002000000` | Restaurant | Tangier | Casa Garcia: Real restaurant, but in Asilah, not Tangier. | R1 | Hidden | None found | UNVERIFIED |
| `…450003000000` | Restaurant | Tangier | Snack Port: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…460002000000` | Restaurant | Agadir | La Cuillere a Pot: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…460003000000` | Restaurant | Agadir | Snack Talborjt: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…460004000000` | Restaurant | Agadir | Le Yacht Club: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…460005000000` | Restaurant | Agadir | Burger Bay: No matching establishment found in OpenStreetMap or by web search. | R1 | Hidden | None found | UNVERIFIED |
| `…510002000000` | Transport | Casablanca | Bus 900 Stadium Express: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…520002000000` | Transport | Rabat | Bus 58 Agdal: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…530001000000` | Transport | Marrakech | Bus L8 Stadium: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…530003000000` | Transport | Marrakech | Medina walking route: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…540001000000` | Transport | Fes | Bus 15 Ville Nouvelle: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…540003000000` | Transport | Fes | Medina walking route: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…550002000000` | Transport | Tangier | Bus 24 Corniche: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…560001000000` | Transport | Agadir | Bus 12 Bay Line: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…560003000000` | Transport | Agadir | Beachfront promenade walk: No source found for this line, walk or shuttle. | R1 | Hidden | None found | UNVERIFIED |
| `…610002000000` | Place | Casablanca | Anfa Fan Zone: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…610003000000` | Place | Casablanca | Corniche Opening Ceremony: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…620002000000` | Place | Rabat | Mechouar Fan Zone: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…620003000000` | Place | Rabat | Kasbah Sound & Light Show: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…630003000000` | Place | Marrakech | Marrakech Fan Park: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…640003000000` | Place | Fes | Bab Boujloud Fan Zone: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…650002000000` | Place | Tangier | Malabata Fan Zone: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…650003000000` | Place | Tangier | Strait Jazz Nights: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…660002000000` | Place | Agadir | Bay Fan Zone: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |
| `…660003000000` | Place | Agadir | Beach Volley Showdown: Invented fan zone or event: none has been announced. | R1 | Hidden | None found | UNVERIFIED |

## Matches

The 12 fixtures (`WC30-M01` to `WC30-M12`) are invented. See `05_FOOTBALL_DATA_REPORT.md`. Status: DEMO DATA.
