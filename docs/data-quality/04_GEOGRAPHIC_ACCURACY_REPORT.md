# Geographic accuracy report

Date: 2026-12-15.

## Method

- Positions come from OpenStreetMap (© OpenStreetMap contributors, ODbL). The source object of each row is in `02_CATALOG_VERIFICATION_INVENTORY.csv`.
- Distances use the Haversine formula with a 12,742 km Earth diameter, from the row to the stadium. The site says "straight line", because a road trip is longer.
- A migration test checks that every shown position is within 25 km of the centre of its own city.
- Map links are plain Google Maps URLs (`https://www.google.com/maps/search/?api=1&query=lat,lon`). **They need no API key, account or billing.** They open the position, not the Google listing of the business.

## Stadium positions

Before, the marker was at the city centre.

| City | Old position | New position | Error |
|---|---|---|---|
| Casablanca | 33.5731, -7.5898 | 33.678196, -7.273658 | 31.5 km |
| Rabat | 34.0209, -6.8416 | 33.959861, -6.889111 | 8.1 km |
| Marrakech | 31.6295, -7.9811 | 31.707010, -7.980396 | 8.6 km |
| Fes | 34.0331, -5.0003 | 34.002638, -4.970113 | 4.4 km |
| Tangier | 35.7595, -5.834 | 35.741143, -5.858542 | 3.0 km |
| Agadir | 30.4278, -9.5981 | 30.427520, -9.540181 | 5.6 km |

`cities.lat/lon` is unchanged: it is still the city centre. The stadium has its own fields.

## Corrected rows

| Entity | Name | City | Old position | New position | Error |
|---|---|---|---|---|---|
| Place | Kasbah Museum | Tangier | 35.7246, -5.8171 | 35.788326, -5.81254 | 7.10 km |
| Hotel | Tangier Kasbah Hostel | Tangier | 35.7248, -5.8203 | 35.787859, -5.812366 | 7.05 km |
| Hotel | Hôtel Zalagh Parc Palace | Fes | 34.0231, -4.9863 | 34.052244, -5.032349 | 5.34 km |
| Restaurant | El Tangerino | Tangier | 35.7424, -5.8371 | 35.777272, -5.798929 | 5.19 km |
| Restaurant | Le Cabestan | Casablanca | 33.5733, -7.6185 | 33.608026, -7.65533 | 5.15 km |
| Hotel | Riad Villa Blanche | Agadir | 30.4332, -9.5892 | 30.389913, -9.594137 | 4.84 km |
| Restaurant | Al-Mounia | Casablanca | 33.5594, -7.5811 | 33.590922, -7.616441 | 4.80 km |
| Transport | Al Boraq high-speed train | Tangier | 35.7608, -5.8342 | 35.77007, -5.785003 | 4.56 km |
| Place | Tanger-Ville Station | Tangier | 35.7601, -5.8337 | 35.77007, -5.785003 | 4.53 km |
| Restaurant | The Ruined Garden | Fes | 34.0302, -5.0072 | 34.062095, -4.977465 | 4.48 km |
| Hotel | Riad Le Calife | Fes | 34.0356, -5.0031 | 34.059916, -4.970949 | 4.01 km |
| Place | Chouara Tannery | Fes | 34.0385, -4.9854 | 34.065918, -4.970992 | 3.33 km |
| Place | Fez Railway Station | Fes | 34.0233, -4.9859 | 34.047243, -5.005276 | 3.21 km |
| Place | Bou Inania Madrasa | Fes | 34.0379, -5.0006 | 34.062251, -4.982693 | 3.17 km |
| Restaurant | Dar Naji | Tangier | 35.7529, -5.8294 | 35.771716, -5.80545 | 3.01 km |
| Place | Agadir Bus Station | Agadir | 30.4129, -9.5942 | 30.41645, -9.565688 | 2.76 km |
| Hotel | Hotel Continental | Tangier | 35.766, -5.8241 | 35.787519, -5.809523 | 2.73 km |
| Place | Kasbah of Agadir Oufella | Agadir | 30.4197, -9.5998 | 30.42974, -9.624762 | 2.64 km |
| Restaurant | Dar Dada | Casablanca | 33.5891, -7.6031 | 33.60414, -7.621635 | 2.40 km |
| Hotel | Palais Faraj | Fes | 34.0409, -4.9921 | 34.057496, -4.97609 | 2.36 km |
| Restaurant | La Bavaroise | Casablanca | 33.5957, -7.6329 | 33.595213, -7.611326 | 2.00 km |
| Restaurant | Café Clock | Marrakech | 31.6291, -7.9844 | 31.613028, -7.987289 | 1.81 km |
| Place | Hassan Tower | Rabat | 34.0207, -6.8408 | 34.024135, -6.822788 | 1.70 km |
| Place | Rabat-Agdal Station | Rabat | 34.0098, -6.8447 | 34.00107, -6.85754 | 1.53 km |
| Place | Casa-Voyageurs Station | Casablanca | 33.5792, -7.5989 | 33.590357, -7.589664 | 1.51 km |
| Hotel | Appart Hôtel Founty Beach | Agadir | 30.4103, -9.5961 | 30.401724, -9.588938 | 1.18 km |
| Restaurant | Dar Yacout | Marrakech | 31.6273, -7.9884 | 31.636567, -7.99348 | 1.14 km |
| Restaurant | Yamal Acham | Rabat | 34.0067, -6.8425 | 34.002465, -6.850923 | 0.91 km |
| Restaurant | Le Saveur du Poisson | Tangier | 35.7761, -5.815 | 35.782555, -5.812568 | 0.75 km |
| Place | Marrakech Railway Station | Marrakech | 31.6303, -8.0101 | 31.630429, -8.017673 | 0.72 km |
| Hotel | Riad Yasmine | Marrakech | 31.6315, -7.9867 | 31.635697, -7.989585 | 0.54 km |
| Restaurant | Le Dôme | Agadir | 30.4203, -9.5951 | 30.421178, -9.600233 | 0.50 km |
| Restaurant | Dar Zaki | Rabat | 34.0281, -6.8383 | 34.026728, -6.83392 | 0.43 km |
| Hotel | La Tour Hassan Palace | Rabat | 34.0186, -6.8337 | 34.019635, -6.829844 | 0.37 km |
| Hotel | Riad Kalaa | Rabat | 34.026, -6.8398 | 34.027892, -6.837525 | 0.30 km |
| Place | Jardin Majorelle | Marrakech | 31.6417, -8.0031 | 31.641368, -8.002916 | 0.04 km |
| Place | Jemaa el-Fnaa | Marrakech | 31.6258, -7.9891 | 31.62585, -7.989239 | 0.01 km |
| Place | Hassan II Mosque | Casablanca | 33.6083, -7.6325 | 33.608227, -7.632399 | 0.01 km |

## Distance to the stadium

| City | Hotels, before | Hotels, now | Restaurants, before | Restaurants, now |
|---|---|---|---|---|
| Casablanca | 0.9 to 4.6 km | 32.7 to 36.0 km | 0.8 to 2.9 km | 32.6 to 36.2 km |
| Rabat | 1.1 to 5.1 km | 8.2 to 8.9 km | 0.9 to 3.4 km | 5.9 to 9.0 km |
| Marrakech | 1.4 to 6.8 km | 6.2 to 13.5 km | 0.6 to 2.4 km | 7.9 to 10.5 km |
| Fes | 0.9 to 4.3 km | 6.1 to 8.0 km | 0.7 to 2.6 km | 6.7 to 6.9 km |
| Tangier | 2.3 to 5.2 km | 6.2 to 7.4 km | 1.1 to 3.5 km | 5.9 to 6.7 km |
| Agadir | 3.1 to 7.2 km | 5.5 to 6.7 km | 1.3 to 4.2 km | 5.1 to 6.1 km |

Casablanca distances are large because the new stadium is in Benslimane province, outside the city.

## Limits

- Taxis and tram lines have no position, so they have no map link.
- OpenStreetMap is edited by volunteers. Each chosen object was looked up by its id, and the web address was tried when it had one. Nobody visited the places.
