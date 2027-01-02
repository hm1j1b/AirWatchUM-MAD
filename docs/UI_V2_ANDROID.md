# UI v2 – Android XML resource set

Material 3 reskin generated from the Figma file **AirWatch UM - Android v2**
(https://www.figma.com/design/XKRKgsb32aVMg4fivYPLFb).
Everything here is **additive** – the existing team layouts (`activity_login`, `activity_main`,
`activity_map`, `activity_new_report`, `activity_report_detail`, `activity_staff_queue`,
`item_student_report`, `item_staff_report`) and `themes.xml` / manifest are untouched.

## Screens → layouts

| # | Figma screen | Layout file |
|---|---|---|
| 01 | Login | `layout/activity_login_v2.xml` |
| 02 | My reports | `layout/activity_my_reports.xml` |
| 03 | New report (full-screen dialog) | `layout/activity_new_report_v2.xml` |
| 04 | Report detail | `layout/activity_report_detail_v2.xml` |
| 05 | Staff queue | `layout/activity_staff_queue_v2.xml` |
| 06 | Update status (bottom sheet) | `layout/bottom_sheet_update_status.xml` |
| 07 | Campus map | `layout/activity_campus_map.xml` |
| 08 | Student empty state | `layout/activity_student_empty.xml` |
| 09 | Staff empty state | `layout/activity_staff_empty.xml` |
| | Report list row (student / staff) | `layout/item_report_student.xml`, `layout/item_report_staff.xml` |

The four names that clashed with existing layouts got a `_v2` suffix. The other three screens are new files.

## New resources

- `values/colors.xml` – appended the M3 colour roles (primary `#0E7C99`, tertiary `#FF7EB3`,
  surface `#F7F9FC`, the rest as `snake_case`: `primary_container`, `on_surface_variant`,
  `status_open`, `status_in_progress`, `status_fixed`, `map_*`, …). Existing `black` / `white` kept.
- `values/strings.xml` – appended 59 new strings (`title_reports`, `status_open`, `detail_*`, `empty_*`, …).
- `values/styles_v2.xml` – `Theme.AirWatchV2` (parent `Theme.Material3.Light.NoActionBar`,
  bottom-sheet overlay, transparent bars) + widget styles `Widget.AirWatchUm.*`
  (toolbar, filled / tonal / text / icon buttons, outlined text field, card, extended FAB,
  filter chip, status chip, bottom nav, bottom sheet).
- `values/type_v2.xml` – 15 Roboto text appearances `TextAppearance.AirWatchUm.*` (M3 type scale).
- `values/dimens_v2.xml` – spacing on the 8 dp grid, radii, bar heights, 412 × 917 frame values.
- `color/` – `nav_item_tint.xml`, `chip_filter_bg.xml`, `chip_filter_stroke.xml`, `chip_filter_text.xml`.
- `menu/menu_bottom_nav.xml` – Reports / Map / Profile.
- `drawable/` – `wave_top.xml`, `wave_bottom.xml` (blue wave backgrounds, exact Figma path data),
  `map_campus.xml` (static campus schematic + status pins), `bg_*` shapes (logo tile, photo tile,
  chip open / in progress / fixed, icon tile, legend, sheet, handle, thumb tile), `dot_*`
  (status dot + legend dot), and 19 Material Symbols Rounded icons as VectorDrawables
  (`ic_water_drop`, `ic_lightbulb`, `ic_delete`, `ic_add`, `ic_arrow_back`, `ic_close`, `ic_image`,
  `ic_check_circle`, `ic_inbox`, `ic_location_on`, `ic_apartment`, `ic_event`, `ic_tag`,
  `ic_arrow_drop_down`, `ic_list`, `ic_map`, `ic_person`, `ic_radio_button_checked`, `ic_radio_button_unchecked`).

## How to use a screen

```java
setContentView(R.layout.activity_my_reports);           // e.g. inside MainActivity
BottomNavigationView nav = findViewById(R.id.bottom_nav);
nav.setSelectedItemId(R.id.nav_reports);                // or R.id.nav_map
```

List screens need a `LinearLayoutManager` + an adapter that inflates
`item_report_student` / `item_report_staff`. Status chip colours per status:

```java
TextView chip = v.findViewById(R.id.report_status);
switch (status) {
    case "Open":        chip.setBackgroundResource(R.drawable.bg_chip_open);
                        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.dot_open, 0, 0, 0);
                        chip.setText(R.string.status_open); break;
    case "In progress": chip.setBackgroundResource(R.drawable.bg_chip_in_progress);
                        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.dot_in_progress, 0, 0, 0);
                        chip.setText(R.string.status_in_progress); break;
    default:            chip.setBackgroundResource(R.drawable.bg_chip_fixed);
                        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.dot_fixed, 0, 0, 0);
                        chip.setText(R.string.status_fixed);
}
```

Bottom sheet (06): inflate `bottom_sheet_update_status.xml` in a `BottomSheetDialogFragment` and set
the `design_bottom_sheet` background to transparent in `onStart()` so the 28 dp corners from `bg_sheet` show.

To try the v2 look, point the app theme at `@style/Theme.AirWatchV2` (currently the manifest uses
`@style/Theme.AirWatchUM` – left alone on purpose).

## Dependencies
No Gradle change needed: `material 1.14.0` (already in `gradle/libs.versions.toml`) brings in
`recyclerview`, `coordinatorlayout` and `constraintlayout` transitively.

## Notes
- Frames are 412 × 917 including the 40 dp status bar and 24 dp gesture bar – do not draw those,
  Android provides them.
- `map_campus.xml` is a static map illustration (412 × 709, `scaleType="centerCrop"`). Swap the
  `ImageView` for the osmdroid map when wiring live data.
- Fonts: Roboto (system font on Android, nothing to bundle). Icons: Material Symbols Rounded.
