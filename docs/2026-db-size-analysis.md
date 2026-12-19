# Save Database Size Analysis

Analysis of `sav/game-career.db` captured on 2026-12-19 to establish a baseline for reducing save-file size.

## Snapshot Overview

- **File size:** `327,639,040` bytes (**312.46 MB**)
- **SQLite layout:** `79,990` pages (`4,096` bytes/page, `0` freelist pages; all `79,990` pages accounted for via B-tree + overflow page walk)
- **Metadata (`softman_game_meta`):** `schemaVersion = 10`, `gameId = career`, `savedAt = 2026-12-19`, `currentDate = 2030-12-31`
- **Tables:** `16` user tables, `1,032,322` total records

## Top 5 Largest Tables by Number of Records

| # | Table | Records | Share of Rows | Table Pages | Total On-Disk (w/ Indexes) |
|---:|---|---:|---:|---:|---:|
| 1 | `softman_lineup_spot` *(tied)* | 326,079 | 31.6% | 41.20 MB | 56.79 MB |
| 2 | `softman_player_record` *(tied)* | 326,079 | 31.6% | 39.92 MB | 55.52 MB |
| 3 | `softman_player_stats` | 299,744 | 29.0% | 69.38 MB | 83.68 MB |
| 4 | `softman_box_score` | 49,411 | 4.8% | 4.28 MB | 6.62 MB |
| 5 | `softman_lineup_info` | 14,292 | 1.4% | 1.80 MB | 2.47 MB |

## Top 5 Largest Tables by Size of Data

The ranking is identical whether sorted by raw payload, table pages only, or total pages including indexes.

| # | Table | Raw Payload | Table Pages | Index Pages | Total On-Disk | Share of DB | Records |
|---:|---|---:|---:|---:|---:|---:|---:|
| 1 | `softman_match_pbp` | 99.04 MB | 104.09 MB | 0.33 MB | 104.43 MB | 33.4% | 7,128 |
| 2 | `softman_player_stats` | 65.37 MB | 69.38 MB | 14.30 MB | 83.68 MB | 26.8% | 299,744 |
| 3 | `softman_lineup_spot` | 38.76 MB | 41.20 MB | 15.59 MB | 56.79 MB | 18.2% | 326,079 |
| 4 | `softman_player_record` | 37.32 MB | 39.92 MB | 15.60 MB | 55.52 MB | 17.8% | 326,079 |
| 5 | `softman_box_score` | 3.94 MB | 4.28 MB | 2.34 MB | 6.62 MB | 2.1% | 49,411 |

## Key Takeaways

- The top 5 tables account for **307.04 MB (98.3%)** of the database file. The remaining 11 tables and `sqlite_master` take ~5.42 MB combined.
- `softman_match_pbp` is the largest table despite having only 7,128 rows (~14.6 KB/match on average, stored across 4,711 B-tree pages and 21,937 overflow pages).
- `softman_player_stats`, `softman_lineup_spot`, and `softman_player_record` together take **195.99 MB (62.8%)**, including **45.49 MB** in indexes alone.
