---
name: Tapestry
description: A metro card drawn as a Lucknow paper kite, with one thread running from it through every trip.
colors:
  cobalt-sky: "#1C4FD8"
  cobalt-sky-night: "#1A3FAE"
  action-night: "#ABC0FF"
  on-action-night: "#0A2472"
  thread-magenta: "#D81E63"
  thread-magenta-night: "#F2598F"
  kite-magenta: "#DB1F64"
  marigold: "#FFB01F"
  marigold-hover: "#FFC24F"
  marigold-figure: "#FFC757"
  leaf: "#08784F"
  leaf-night: "#0B5F42"
  on-leaf-night: "#E2FFF1"
  ink: "#14204A"
  ink-night: "#E4EAFF"
  quiet-ink: "#46537F"
  quiet-ink-night: "#B3BEE4"
  paper: "#EEF3FF"
  paper-night: "#0B1230"
  bar: "#E2EAFF"
  bar-night: "#151F48"
  selected: "#CFDCFF"
  selected-night: "#2B3E7D"
  rule-line: "#BFCCF0"
  rule-line-night: "#34406F"
  outline: "#6B78A5"
  outline-night: "#7F8BB8"
  thread-faint: "#7886B5"
  thread-faint-night: "#6573A3"
  white: "#FFFFFF"
typography:
  display:
    fontFamily: "Anek Latin"
    fontSize: "76px"
    fontWeight: 700
    lineHeight: "76px"
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
    fontVariation: "'wdth' 80"
  display-medium:
    fontFamily: "Anek Latin"
    fontSize: "45px"
    fontWeight: 700
    lineHeight: "52px"
    letterSpacing: "-0.01em"
    fontFeature: "tnum"
    fontVariation: "'wdth' 80"
  display-small:
    fontFamily: "Anek Latin"
    fontSize: "36px"
    fontWeight: 700
    lineHeight: "44px"
    letterSpacing: "0"
    fontFeature: "tnum"
    fontVariation: "'wdth' 80"
  headline:
    fontFamily: "Anek Latin"
    fontSize: "28px"
    fontWeight: 700
    lineHeight: "36px"
    letterSpacing: "0"
    fontFeature: "tnum"
  headline-small:
    fontFamily: "Anek Latin"
    fontSize: "24px"
    fontWeight: 700
    lineHeight: "32px"
    letterSpacing: "0"
    fontFeature: "tnum"
  title-large:
    fontFamily: "Anek Latin"
    fontSize: "22px"
    fontWeight: 700
    lineHeight: "25px"
    letterSpacing: "0"
    fontFeature: "tnum"
  title:
    fontFamily: "Anek Latin"
    fontSize: "17px"
    fontWeight: 600
    lineHeight: "24px"
    letterSpacing: "0"
    fontFeature: "tnum"
  body:
    fontFamily: "Anek Latin"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: "24px"
    letterSpacing: "0"
    fontFeature: "tnum"
  body-medium:
    fontFamily: "Anek Latin"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: "20px"
    letterSpacing: "0"
    fontFeature: "tnum"
  label-large:
    fontFamily: "Anek Latin"
    fontSize: "15px"
    fontWeight: 600
    lineHeight: "20px"
    letterSpacing: "0"
    fontFeature: "tnum"
  label:
    fontFamily: "Anek Latin"
    fontSize: "13px"
    fontWeight: 600
    lineHeight: "16px"
    letterSpacing: "0"
    fontFeature: "tnum"
  site-h1:
    fontFamily: "Anek, system-ui, sans-serif"
    fontSize: "clamp(3.1rem, 7.4vw, 6rem)"
    fontWeight: 700
    lineHeight: 0.98
    letterSpacing: "-0.015em"
    fontVariation: "'wdth' 80"
  site-h2:
    fontFamily: "Anek, system-ui, sans-serif"
    fontSize: "clamp(2.5rem, 4.8vw, 4.1rem)"
    fontWeight: 700
    lineHeight: 0.98
    letterSpacing: "-0.015em"
    fontVariation: "'wdth' 80"
  site-body:
    fontFamily: "Anek, system-ui, sans-serif"
    fontSize: "1.1875rem"
    fontWeight: 400
    lineHeight: 1.55
rounded:
  bar: "4px"
  chip: "8px"
  card: "20px"
  button: "30px"
  pill: "9999px"
spacing:
  gap: "8px"
  row-gap: "10px"
  text-gap: "16px"
  page: "24px"
  section: "32px"
  list-text: "56px"
components:
  button-primary:
    backgroundColor: "{colors.cobalt-sky}"
    textColor: "{colors.white}"
    typography: "{typography.label-large}"
    rounded: "{rounded.pill}"
    padding: "8px 24px 8px 16px"
    height: "40px"
  button-primary-night:
    backgroundColor: "{colors.action-night}"
    textColor: "{colors.on-action-night}"
    typography: "{typography.label-large}"
    rounded: "{rounded.pill}"
    padding: "8px 24px 8px 16px"
    height: "40px"
  button-download:
    backgroundColor: "{colors.marigold}"
    textColor: "{colors.ink}"
    rounded: "{rounded.button}"
    padding: "4px 30px 0"
    height: "60px"
  button-download-hover:
    backgroundColor: "{colors.marigold-hover}"
    textColor: "{colors.ink}"
  chip-selected:
    backgroundColor: "{colors.selected}"
    textColor: "{colors.ink}"
    typography: "{typography.label-large}"
    rounded: "{rounded.chip}"
    height: "32px"
  kite-card:
    backgroundColor: "{colors.kite-magenta}"
    textColor: "{colors.white}"
    typography: "{typography.title-large}"
    rounded: "{rounded.card}"
    padding: "20px"
    width: "340px"
  activity-row:
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    padding: "10px 24px 10px 56px"
  navigation-bar:
    backgroundColor: "{colors.bar}"
    textColor: "{colors.quiet-ink}"
    height: "80px"
  navigation-item-selected:
    backgroundColor: "{colors.selected}"
    textColor: "{colors.cobalt-sky}"
    rounded: "{rounded.pill}"
    width: "56px"
    height: "32px"
  savings-band:
    backgroundColor: "{colors.leaf}"
    textColor: "{colors.white}"
    padding: "24px 24px 12px"
---

# Design System: Tapestry

## Overview

**Creative North Star: "The Kite on One Thread"**

Tapestry's world is called Patang, after the paper kites of Lucknow. The travel card is a kite made of flat tissue panels and bamboo, flying against a solid cobalt sky. One thread leaves its spine and runs down the page, and each trip is a knot tied on it. The same thread and the same card appear in the Android app and on the landing page.

Colour comes in whole fields: a cobalt sky, a pale sky-tinted page and, where money was saved, a leaf green band. The page itself is plain. Text and figures sit straight on it, without boxes around them, so the card is the only object with depth.

The app uses Material 3 controls in the Patang palette and typeface. It follows the phone's light or dark setting. At night the page turns navy and the sky deepens, while the kites keep their daytime colours.

**Key Characteristics:**
- A cobalt field with a tilted 3D stack of paper kite cards.
- One continuous thread, white on colour fields and magenta on the page.
- Large condensed figures with everything else in the same family at normal width.
- Lists and figures on an open page, with no card grid.
- A complete light and dark palette in the app. The landing page is light only.

## Colors

The palette is saturated kite paper on blue sky, with neutrals that are all tinted blue. Tokens ending in `-night` are the app's dark theme values.

### Primary
- **Cobalt Sky** (#1C4FD8, night #1A3FAE): the field behind the card stack, the landing page hero and footer, and the splash screen. In the light app it also marks actions: filled buttons, text buttons and the selected navigation label.
- **Night Action Blue** (#ABC0FF): replaces cobalt for actions in the dark app, with deep blue text (#0A2472) on filled buttons.

### Secondary
- **Thread Magenta** (#D81E63, night #F2598F): the thread, trip knots, the current month's line, the highest weekday bar and the NFC sign in the scan sheet. Success uses leaf and failure uses the error colour.
- **Kite Magenta** (#DB1F64): the paper colour of the Gulabi card, the same in both themes. It belongs to card art, not to the interface.

### Tertiary
- **Leaf** (#08784F, night #0B5F42): the savings band in the app and the savings section on the landing page. It is also the paper of the Dhaani card.
- **Marigold** (#FFB01F): card art in the app. On the landing page it is the download button and the slider's kite-shaped handle, both on coloured fields. A lighter marigold (#FFC757) sets the yearly saving on leaf.

### Neutral
- **Ink** (#14204A, night #E4EAFF): main text and the top-up kite on the thread. The light value also draws the bamboo on card art and the frame around phone screenshots.
- **Quiet Ink** (#46537F, night #B3BEE4): dates, scan time, helper text and chart axis labels.
- **Paper** (#EEF3FF, night #0B1230): the page behind everything below the sky.
- **Bar** (#E2EAFF, night #151F48): the bottom navigation bar.
- **Selected** (#CFDCFF, night #2B3E7D): the navigation indicator and the chosen filter chip.
- **Rule Line** (#BFCCF0, night #34406F): chart gridlines and dividers.
- **Faint Thread** (#7886B5, night #6573A3): the comparison series in charts.

### Named Rules
**The Reserved Magenta Rule.** In the interface, magenta means the thread or the data tied to it. Controls are never magenta. Card art is exempt, because a kite is made of whatever paper it is made of.

**The Action Colour Rule.** Actions on the page are cobalt, or night action blue in the dark app. An action on a cobalt field needs another colour: the landing page uses marigold with ink text.

**The Chart Pair Rule.** Magenta and leaf green are never paired as chart series, because they fail red-green colour-blind separation. Charts set magenta against a blue-grey neutral.

## Typography

**Display Font:** Anek Latin at 80% width
**Body Font:** Anek Latin at 100% width (with system-ui, sans-serif on the landing page)

**Character:** One variable family does all the work. Narrowed and bold, it makes tall, compact figures. At normal width it is open and easy to read.

App sizes are in sp and scale with the phone's font setting; the frontmatter writes them as px at default scale. Sizes not set by the theme come from the Material 3 scale.

### Hierarchy
- **Display** (700, 76sp, 76sp line, narrow): the balance on the home screen, and nothing else.
- **Display Medium** (700, 45sp, narrow): the month's total on Insights.
- **Display Small** (700, 36sp, narrow): the discount percentage in Settings.
- **Headline** (700, 28sp): the lifetime saving, scan results and the first-run heading.
- **Headline Small** (700, 24sp): the app name, screen titles and sheet titles.
- **Title Large** (700, 22sp, 25sp line): month and section headings, month totals and the card's nickname.
- **Title** (600, 17sp): trip names and amounts.
- **Body** (400, 16sp): explanations.
- **Body Medium** (400, 15sp): dates and secondary details.
- **Label** (600, 15sp for buttons, 13sp for charts): controls, chart keys and axis values.
- **Landing headings** (700, narrow, 0.98 line height): the hero line runs from 3.1rem to 6rem and section headings from 2.5rem to 4.1rem. Landing body text is 1.1875rem with a 34em maximum width.

### Named Rules
**The One Biggest Number Rule.** Each app screen has at most one narrow display figure, and it answers the question the screen is about.

**The Tabular Figures Rule.** Every app text style turns on tabular figures, so digits line up from row to row.

## Layout

The phone screen reads top to bottom in one column. The cobalt sky holds the app name and card stack, then come the balance, the scan button and the thread of recent trips. The page margin is 24dp.

The thread runs 32dp from the left edge. Trip text starts at 56dp, clear of the knots. Amounts share one right column that ends at the 24dp margin, and month totals in the trip list end on the same line. Rows are at least 64dp tall. Lists and charts stop at 640dp. From 700dp wide, the balance sits on the sky beside the card with a marigold button, and the thread drops straight into the trips.

The card is at most 340dp wide, with 30dp kept clear on each side and 36dp of sky below. On wider windows it stays centred at that width, and Material's navigation moves from the bottom bar to a rail on the left. The rest of the page stays left-aligned.

Insights uses the same margins. Section headings have 32dp above them, and the savings band runs from edge to edge.

On the landing page, sections alternate paper, leaf and cobalt at full width. Copy sits to the right of a margin reserved for the thread. The outer edge is clamp(24px, 5vw, 80px) and sections have clamp(80px, 12vw, 170px) above and below. Below 860px the page becomes one column, the card moves above the headline, the download button fills the width, and the thread runs down the right edge of the hero before crossing to the left margin.

### Named Rules
**The One Amount Column Rule.** Amounts in a list align right in a single column. Nothing floats over that column, which is why the scan button sits under the balance.

## Elevation & Depth

The page is flat. Lists, figures, charts and the savings band have no shadow, and fields of colour separate the areas. Menus, dialogs and sheets keep Material 3 behaviour.

The card carries nearly all the depth. In the app it leans 3 degrees and tips back 8 degrees. It has a visible paper edge, a darker shade of its own colour, and a soft navy shadow that slides as it turns. Light rakes across the kite with the rotation and never over the text. Tissue panels overlap, so two colours make a visible third. Turned over, the card shows the same kite faintly through a darker back. Cards behind it rise 15dp, shrink by 5.5% and darken with each step.

### Shadow Vocabulary
- **App card shadow** (six rounded layers of #071340 at 4.5% each, spreading 2.5dp per layer, dropped 10dp plus 0.8dp per degree of backward tilt): under each card in the stack.
- **Landing back cards** (`box-shadow: 0 20px 50px #07134055`): the two cards behind the front one.
- **Landing phone frame** (`box-shadow: 0 30px 60px -20px #14204a66`): screenshots only.

### Named Rules
**The Only Object Rule.** The card has thickness, tilt and shadow. Page content around it stays flat.

## Shapes

The main shape is the kite: a square standing on its corner, crossed by a straight spine and a bowed spar. It is large on the card, small as the top-up mark on the thread, and is the slider handle on the landing page. Its panels are flat, straight-edged and hard against each other, with one translucent sheet overlapping the upper right.

The kite is cropped by the right side of the card, with its spine at 73% of the width. The left half stays clear for text. Cards have gently rounded corners (20dp) and bank card proportions (1.586 to 1).

Buttons are full pills. Filter chips have 8dp corners. Chart bars are rounded only at the top (4dp) and stand square on their base. The savings band has square corners because it touches both screen edges.

## Components

### Buttons
Plain and confident, with sentence-case labels that name the action.
- **Shape:** full pill, 40dp tall in the app and 60px on the landing page.
- **Primary:** cobalt with white text, or night action blue with deep blue text in the dark theme. The scan button adds a contactless icon.
- **Download:** marigold with ink text and a download icon, used on cobalt.
- **Hover / Focus:** the download button lightens and rises 2px over 0.2 seconds, then drops 1px when pressed. App buttons use Material 3 states.
- **Secondary:** a Material tonal button for the sample cards choice. Text buttons handle minor actions such as "See all trips". Removing a card uses the Material error colour.

### Chips
- **Style:** outlined Material filter chips with 8dp corners and 8dp between them.
- **State:** the chosen chip fills with the pale selected blue. The trip list uses three: All, Trips and Top-ups.

### Cards / Containers
The travel card is the only card in the system. Everything else sits directly on the page or in a full-width band.

### Kite Card
- **Papers:** Gulabi is magenta with a marigold kite. Dhaani is leaf with a paper and marigold kite and a cobalt band. Basanti is marigold with magenta, leaf and paper quarters. Neel is ink with a blue kite and two chevrons. Text is white, except on Basanti, where it is ink.
- **Edges:** #A8124A for Gulabi, #04543A for Dhaani, #D08A08 for Basanti and #0A1230 for Neel.
- **Front:** nickname and card type at the top left, last four digits at the bottom left.
- **Back:** flat paper with four label and value rows.
- **Motion:** in the app, dragging turns the card in 3D by up to 38 degrees. A swipe past 28% of its width sends it to the back of the stack, and a tap turns it over with a slightly loose spring. It also leans with the phone. The landing card leans towards the mouse and turns over when clicked or dragged.
- **Reduced motion:** the lean stops when animations are turned off, and the landing card changes pose without easing.

### Thread and Knots
- **Thread:** a 2dp line in the app and 2.5px on the landing page. It leaves the kite's spine, sweeps right past the balance and drops to the left of the trip list. It draws itself in over 0.7 seconds when a card is shown. On the landing page, scrolling draws it.
- **Colour change:** it is white on cobalt or leaf and magenta on the page, switching exactly at the boundary.
- **Trip knot:** a filled magenta circle whose radius runs from 4dp at this card's lowest fare to 11dp at its highest, and sits in the middle when every fare is the same. A 3dp gap in the page colour separates it from the thread.
- **Top-up:** a small ink kite, 9dp from centre to corner, with a plus sign before the amount.
- **Older trips:** an open magenta ring, for spending the card no longer lists in detail.
- **Landing knots:** these mark section headings, not fares, and are sized by hand.

### Charts
- **Month line:** this month is a solid 2.5dp magenta line with a dot on the latest or touched day. Last month is a dashed 2dp neutral line. The key above the chart shows both values and follows the finger.
- **Weekday bars:** 24dp wide, neutral, with the highest day in magenta. Tied days are all magenta. Each bar has its value above and its day below.
- **Frame:** three thin horizontal gridlines, with no vertical axis line.

### Savings Band
A full-width leaf field with the lifetime saving as a headline. The sentence below gives the month's share and says the figure is an estimate based on the chosen discount.

### Inputs / Fields
- **Text fields:** Material outlined fields with a floating label, used to name stations and cards.
- **App slider:** the Material slider sets the discount, with the percentage shown large above it.
- **Landing slider:** a 4px white track with a 28px marigold kite as the handle.
- **Paper picker:** four small kite cards. The chosen one has a 3dp outline in the action colour.

### Navigation
Three destinations: Card, Trips and Insights. The selected item has a pale blue pill, a filled icon where one exists, and a cobalt label. The others stay in quiet ink. The bar becomes a rail on wide windows. Settings opens from the gear in the sky.

## Do's and Don'ts

### Do:
- **Do** keep amounts in one right-aligned column, with tabular figures.
- **Do** scale trip knots by fare, within the 4dp to 11dp radius range.
- **Do** switch the thread to white wherever it crosses cobalt or leaf.
- **Do** give every new colour role a light and a dark value in the app.
- **Do** tell chart series apart by line style or a direct label as well as by colour.
- **Do** keep the left half of a card face clear for its name and number.
- **Do** say "estimated" beside a savings figure in the app.

### Don't:
- **Don't** pair magenta and leaf green as chart series.
- **Don't** use magenta for buttons, links or selected controls.
- **Don't** put trips, totals or charts inside shadowed boxes.
- **Don't** float a button over the amount column.
- **Don't** recolour the kites for dark mode. Only the sky, page and interface change.
- **Don't** use a near-black premium wallet look or a grid of stat cards, which the chosen direction refuses.
