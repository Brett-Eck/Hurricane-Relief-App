# Hurricane Relief App

Our **Hurricane Relief App** is designed to help people affected by hurricanes find the resources and support they need.

Users can create relief requests, view available shelters, and receive assistance based on their situation. Volunteers can also view and accept relief requests based on qualifications. The goal of the app is to keep hurricane relief information organized and make it easier for people to get help.

## Development

### Build and run

Use JDK 17 or newer. The included Maven wrapper downloads Maven on its first run, so a separate Maven installation is not required. Run these commands from the repository root (the directory containing `pom.xml`):

```sh
./mvnw clean compile
./mvnw javafx:run
```

The JavaFX application opens Overview. The sidebar switches between Overview, Relief Requests,
Find Shelter, and Storm Updates. Use **Log in** on Overview with an existing account's email or
username and password. Signed-in volunteers also see **Volunteer requests** in the sidebar.
Other accounts and logged-out visitors cannot view that page's request data or accept requests through it.

The volunteer page shows up to three open requests whose assistance types all match the volunteer's
profile. Medical assistance matches CPR, AED, or NRP; transportation needs a vehicle; debris removal
needs a chainsaw, saw, or axe; veterinary assistance needs the VETERINARY certification. Requests
already accepted, assigned, completed, in progress, or submitted by the volunteer are excluded.
Recommendations prioritize the same ZIP code, then the same city and state, then the same state;
other states follow and unknown proximity comes last. Relevant capabilities break ties. These are
address-area comparisons, not travel distances; ZIP-only records can only establish a same-ZIP match.
If fewer than three suitable requests exist, the page shows the available matches or an empty state.

Accepting a request rechecks its current availability and capabilities, records the volunteer's
username, and saves its accepted and IN_PROGRESS state to `json/reliefRequests.json`. The save
preserves other request fields and replaces the file atomically. Claims are serialized within the
running application. The accepted request leaves the recommendations and the next match appears.
The **Accepted by you** section lists all saved assignments for the signed-in volunteer, with
in-progress work first and completed work retained. It updates after acceptance and when refreshed;
another volunteer's assignments are never included.
Click an accepted card or **View map & route** to open its map, with the volunteer's saved location
as the starting point and the request's victim location as the destination. The page includes a
back button and a route retry action. Access is checked against the saved assignment when opening
or retrying the route. Missing locations produce an explanatory message; ZIP-only locations are
labeled as approximate area routes.

Driving routes use the existing map service and require `MAP_API_KEY` in the environment before
starting the application, for example `MAP_API_KEY=your_key ./mvnw javafx:run`. Map tiles also need
an internet connection. Route lookups run in the background; leaving the page cancels pending work.

Find Shelter embeds a nearby-shelter map. It starts from the signed-in user's ZIP code, or asks
guests to enter one. **Show shelters** maps every saved shelter within the selected 25-, 50-, or
100-mile radius (50 by default), using approximate straight-line distance from the ZIP-code area.
Marker popups show shelter names and addresses. Failed shelter lookups are counted without hiding
successful results. Geocoding also requires `MAP_API_KEY`; results are cached for searches on the
current page, and leaving the page cancels pending lookups.
Run the focused tests with `./mvnw -Dtest=VolunteerRequestServiceTest test`.

Run the existing model tests with `./mvnw test`. On Windows, use `mvnw.cmd` instead of `./mvnw`.

### Project layout

- `src/main/java/`: application, controllers, models, and location utilities.
- `src/main/resources/`: FXML screens and other application resources.
- `src/test/java/`: model tests.
- `src/test/resources/`: test fixtures.
- `json/`: runtime data; run from the repository root so reads and writes use this directory.
- `target/`: generated Maven output, ignored by Git.

### FXML and styling

The screens in `src/main/resources/com/hurricane/FXMLFiles/` use the shared JavaFX stylesheet
`src/main/resources/com/hurricane/styles.css`. Each FXML declares its stylesheet, so Scene Builder
can show the same styles as the running app.

Keep text, `fx:id`, event handlers, control structure, and layout coordinates in FXML. The shared
stylesheet defines one palette and reusable roles: ordinary buttons are primary actions;
`secondary-button`, `link-button`, and `nav-button` cover the other actions. Use `page-title`,
`heading`, `caption`, and `muted` for text, and `card` or `bg-*` for surfaces and artwork.
The larger Scene Builder layouts use `large-ui` to scale the same text styles. There are no
screen-specific style variants. Change the palette at the top of CSS to update every page.
`map.css` belongs to the WebView's HTML map and uses browser CSS.

`app-shell.fxml` and `AppShellController` own the sidebar and header for every application page,
including login and signup. Navigation replaces only the body, updates the selected page and
account details, and keeps the shared controls outside the scrolling content. Edit the shell to
change navigation or header layout; body FXML files contain only their page-specific content.
Login and signup forms center in the available space. Fixed Scene Builder canvases use `ScaledView`
to fit the content width, with vertical scrolling for tall pages. Initial window bounds include
the title bar and stay within the usable screen area.

In VS Code, reload the Maven project after pulling this directory change. If old source folders still appear, run **Java: Clean Java Language Server Workspace** from the Command Palette. Select **Hurricane Relief App** to launch the GUI. This uses `Launcher` to start JavaFX with the IDE's dependency classpath. The terminal alternative is `./mvnw javafx:run`.

The optional, separate `LocationApp/` project is not part of the root Maven build.

## Requirements

[Requirements Document](docs/Hurricane_Relief_ChadGPT.pdf)

## Code Design

[UML Class Diagram](docs/uml_class_diagram.pdf)

[User Sequence Diagram](docs/uml_sequence-diagram1.pdf)

[Volunteer Sequence Diagram](docs/uml_sequence_diagram2.pdf)

## Project Board

[Project Board](https://github.com/users/Brett-Eck/projects/2/views/2) 

## Prototype

[Prototype](https://www.figma.com/site/9aZHn8PBG2RD942gWfUsoX/Hurricane-Relief?node-id=0-1&p=f&t=WGsmUa2f1KJLT7hM-0) 

## YouTube Walkthrough
[Video](https://youtu.be/VBnKbZDPxsU)

## Our Team

| Team Members | Role |
| --- | --- |
| Brett Eckstrom | Team Member |
| Ethan Evans | Team Member |
| Dominic Gonzalez | Team Member |
| Jonny Shank | Team Member |
| Noah Yesh | Team Member |
