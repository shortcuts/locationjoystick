# Changelog

## [1.10.0](https://github.com/shortcuts/locationjoystick/compare/v1.9.0...v1.10.0) (2027-01-01)


### Features

* add cooldown UI ([#143](https://github.com/shortcuts/locationjoystick/issues/143)) ([fc366f5](https://github.com/shortcuts/locationjoystick/commit/fc366f5c0a0cebdd70f58d98204aac7faaedbefb))
* **app:** replace Home and the side menu with a floating navigation bar ([fc092f5](https://github.com/shortcuts/locationjoystick/commit/fc092f5296e5382a5ef9b329e6587bdc4d88dab6))
* **map:** offer one clear step for a picked place or route ([f6c7a35](https://github.com/shortcuts/locationjoystick/commit/f6c7a35574868405df03122d6b0771703ecb53db))
* **map:** show the cooldown in the status banner ([f2d6b1f](https://github.com/shortcuts/locationjoystick/commit/f2d6b1f06dc578092ba272d9467a1e4edc549fd0))
* **onboarding:** show only the missing setup step, and ask the rest later ([1b89990](https://github.com/shortcuts/locationjoystick/commit/1b899901c4197ab4c65970fdf74f6f11f44c2b97))
* **settings:** open a chosen app on Start ([501ac52](https://github.com/shortcuts/locationjoystick/commit/501ac52a3252e41afaee86cae75008700f92099d))


### Bug Fixes

* **location:** bring back the real location when Android keeps the spoofed fix ([4e4b8b1](https://github.com/shortcuts/locationjoystick/commit/4e4b8b15ff221ce2fdb5a0e0c5bfea88f10b92e9))
* **location:** keep a late tick from restarting Google mock mode after Pause ([351999b](https://github.com/shortcuts/locationjoystick/commit/351999b8130a724f8dd60028dde8d6bc028931ed))
* **map:** keep the hint off the buttons and show one Chinese script ([5603588](https://github.com/shortcuts/locationjoystick/commit/56035887cf0f20e9ed55fd1085c8a4cd9b647e61))
* **map:** treat a place on the default map centre as chosen ([1473971](https://github.com/shortcuts/locationjoystick/commit/147397149577fee8ea3c709ffa024c64d4bf0742))

## [1.9.0](https://github.com/shortcuts/locationjoystick/compare/v1.8.0...v1.9.0) (2026-12-26)


### Features

* **control-api:** import GPX text and list routes without waypoints ([3163a21](https://github.com/shortcuts/locationjoystick/commit/3163a21ede35d67586856636f51f29d8dd2e030e))
* **control-api:** join a group and finish onboarding over adb ([d20357f](https://github.com/shortcuts/locationjoystick/commit/d20357fed485af1ea8db7bfe331c0e9727056360))
* **control-api:** report route progress and why a route ended ([0cedcb1](https://github.com/shortcuts/locationjoystick/commit/0cedcb103c36f65426d9b28f31d9afd0cfe899b0))
* **control-api:** set a route's group on create and update ([cb9c71f](https://github.com/shortcuts/locationjoystick/commit/cb9c71f8460346f5cb9508bfaa51887ae5577d0d))
* **control-api:** start spoofing at coordinates, never at the map default ([162ee20](https://github.com/shortcuts/locationjoystick/commit/162ee20be804aa421acd24fe8cc75609a78e0b4c))
* **map:** fall through on empty search and bias to map center ([02b1bf1](https://github.com/shortcuts/locationjoystick/commit/02b1bf1bbea5476cee2bbc7d71d320e40a83b531))
* **map:** show saved favorites and routes on the map ([5f1f9c9](https://github.com/shortcuts/locationjoystick/commit/5f1f9c9b2959ee9d06914ff159c401b01a9962ce))
* **roaming:** confine a roam to a drawn, rotatable rectangle ([cdec7ba](https://github.com/shortcuts/locationjoystick/commit/cdec7ba0cb7428b486e1363b5d1aa353c88b5139))
* **roaming:** keep a roam inside a shape drawn with a finger ([ec53adf](https://github.com/shortcuts/locationjoystick/commit/ec53adfe560d25f59c3b059a45a50ea097e7146d))


### Bug Fixes

* **api:** answer an idle teleport only once the position has moved ([10a263f](https://github.com/shortcuts/locationjoystick/commit/10a263ff0ac0e0eb468eb716948cb44dc6e9df26))
* **api:** stop reporting an old roam or route end when the next one begins ([8bfc7b2](https://github.com/shortcuts/locationjoystick/commit/8bfc7b26ee9f670c4838c24e095eca47a996a83e))
* **control-api:** report the cooldown wait instead of always none ([14296a1](https://github.com/shortcuts/locationjoystick/commit/14296a107766d495fd2593c75d3f45658ed46d41))
* **group:** return to the stored role when an adb join times out ([69c5e0e](https://github.com/shortcuts/locationjoystick/commit/69c5e0e6cfe24a59ac9ac0535633269f59fc0e3e))
* **map:** draw a saved route's dot only at its start, and add a wiki page and device test ([d46b7d5](https://github.com/shortcuts/locationjoystick/commit/d46b7d576269f0b457aa1c54dd14ae4cdb8c8225))
* **reconnect:** count a delivered tap against the budget when the gate closes after it ([6b7c624](https://github.com/shortcuts/locationjoystick/commit/6b7c6241ca8c59fc875620110296de4033e01439))
* **reconnect:** count a tap made by a check that then times out ([9d4a3ff](https://github.com/shortcuts/locationjoystick/commit/9d4a3ff59e76479331f6776ad439e716d6485366))
* **reconnect:** ignore a ball shape away from the right edge ([c4e104e](https://github.com/shortcuts/locationjoystick/commit/c4e104eb45e24142193e18912760b90a99b6d493))
* **reconnect:** post the gate-closed notice only after the game was in front ([9b15dd0](https://github.com/shortcuts/locationjoystick/commit/9b15dd02e0a4a136008b8047bca2416c61c78f8e))
* **reconnect:** post the gate-closed notice only while the game is in front ([3fd7075](https://github.com/shortcuts/locationjoystick/commit/3fd70759f3c2cb9ba61491b2968d93cd5e075ab7))
* **reconnect:** reword the paused notice to match when it now fires ([5b70e6e](https://github.com/shortcuts/locationjoystick/commit/5b70e6e069f8437b30ed339d7a30b4ecf04ab01f))
* **replay:** clear stop count when a route is replaced ([2b3b487](https://github.com/shortcuts/locationjoystick/commit/2b3b4872258fa1ac4a0426a217372b7d5f85b099))
* **replay:** end a saved route when a walk replaces it ([b6642ae](https://github.com/shortcuts/locationjoystick/commit/b6642ae3ebfd9cf013a9e11a08f02c5939ce2f02))
* **replay:** stop a teleport route when a drawn or tapped walk replaces it ([c5ffb4b](https://github.com/shortcuts/locationjoystick/commit/c5ffb4b321033f63ab54a79e96f452fe3d9e5210))
* **roaming:** drop a preview planned for an old area or mode ([5b9718e](https://github.com/shortcuts/locationjoystick/commit/5b9718ec791cebd82b084c410daf2b8c93134be6))
* **roaming:** keep the roam line when a paused route is cancelled ([042ee3d](https://github.com/shortcuts/locationjoystick/commit/042ee3d4b1817f792b5524f6295a4c4d418b3deb))
* **roaming:** stop following the position while an area is drawn ([c837bf4](https://github.com/shortcuts/locationjoystick/commit/c837bf40d4b0b96c37f58f9d4e74123a33e20343))
* **roaming:** walk straight inside the area when no road is near ([eb8822e](https://github.com/shortcuts/locationjoystick/commit/eb8822eca52d76b415e23be343f126bfc4e368c1))
* **tap-to-walk:** keep a paused walk paused when a newer map re-aims it ([753dd12](https://github.com/shortcuts/locationjoystick/commit/753dd12b003348b1d5d01a77abc1c391c7e14f93))
* **tap-to-walk:** keep a road-walk tap re-aimable while the router answers ([7880ef6](https://github.com/shortcuts/locationjoystick/commit/7880ef6ece999904e986bec24963bbb693e8a19f))
* **tap-to-walk:** keep a tap over a roam open to a corrected map ([3c87baa](https://github.com/shortcuts/locationjoystick/commit/3c87baa578c52d0a416e1fc0075ae893be2b9dff))
* **tap-to-walk:** keep aiming through a tick that lands before the walk's step ([87b5d1a](https://github.com/shortcuts/locationjoystick/commit/87b5d1a3d8a755bbe372bc8d21ac27128ad84578))
* **tap-to-walk:** read nothing when the screenshot's software copy fails ([beade95](https://github.com/shortcuts/locationjoystick/commit/beade95dd01b6480d81c1451168348855887a525))
* **tap-to-walk:** recycle a screenshot whose read is cancelled before the copy ([f5f96ec](https://github.com/shortcuts/locationjoystick/commit/f5f96ec9494d994393a8a41a81fdb3825075ee7d))

## [1.8.0](https://github.com/shortcuts/locationjoystick/compare/v1.7.0...v1.8.0) (2026-12-19)


### Features

* **location:** optional Play services fused mock mode ([d98e0eb](https://github.com/shortcuts/locationjoystick/commit/d98e0ebc39d8aa2f7447ff841a73158d7228d5d9))


### Bug Fixes

* **location-links:** open named places and show search results in the app language ([b94196c](https://github.com/shortcuts/locationjoystick/commit/b94196c52adc6affcdea90c8c728302760eb095f)), closes [#136](https://github.com/shortcuts/locationjoystick/issues/136)
* **location:** hold the last fix during a suspended pause ([22bc433](https://github.com/shortcuts/locationjoystick/commit/22bc433fc502d7634eab234204b9dd64e20b5aec))
* **location:** keep a Pokémod teleport while the widget is paused ([1386cb0](https://github.com/shortcuts/locationjoystick/commit/1386cb065c3c807ff7de28c0e3bfeb2483711092))
* **settings:** select new hot entries automatically ([8b73eb3](https://github.com/shortcuts/locationjoystick/commit/8b73eb3fc79b03b78f60e801677c032c4e372518))

## [1.7.0](https://github.com/shortcuts/locationjoystick/compare/v1.6.0...v1.7.0) (2026-12-18)


### Features

* add daily workflow to refresh hot locations and routes ([e55dc88](https://github.com/shortcuts/locationjoystick/commit/e55dc88910e6dbb865712f7308211d6cb3b9af6b))

## [1.6.0](https://github.com/shortcuts/locationjoystick/compare/v1.5.0...v1.6.0) (2026-12-17)


### Features

* **app:** target API 37 and request local network permission ([ae339eb](https://github.com/shortcuts/locationjoystick/commit/ae339eb0100ad18a79bfae8e71c345a79a0f672c))
* **i18n:** add French app locale ([9592478](https://github.com/shortcuts/locationjoystick/commit/95924782218e5a982215e333b947e6a6342ede6c))
* **i18n:** add Spanish locale ([9894898](https://github.com/shortcuts/locationjoystick/commit/9894898722f96ce4f7c372a1dcff60ba8237d6e2))
* **localization:** add Japanese app locale ([6d079af](https://github.com/shortcuts/locationjoystick/commit/6d079af051046642ab4d47f38afa7e0337ad6375))
* **play:** ask for a Play review after repeated successful sessions ([dc8c2ea](https://github.com/shortcuts/locationjoystick/commit/dc8c2eac4782b671eb5c46aed25ae6f976c4a708))
* **reconnect:** expose loop state and restart over Control API and adb ([0ec464d](https://github.com/shortcuts/locationjoystick/commit/0ec464d03fa8d584c750c967bdae7f9b539cdfca))


### Bug Fixes

* **location:** wrap the restart branch under the line limit ([6c52a93](https://github.com/shortcuts/locationjoystick/commit/6c52a93088a325a82447013f3bd01dfb032f0504))
* Makefile ([8c7dbc7](https://github.com/shortcuts/locationjoystick/commit/8c7dbc7777ca848acc5698aa2b30eb322e30d8cd))
* **map:** stop writing static final userAgentString by reflection ([b1da357](https://github.com/shortcuts/locationjoystick/commit/b1da357c91ea615277a3d1375a5b97997b0021ee))
* **reconnect:** time out a hung check and log loop gating ([929205f](https://github.com/shortcuts/locationjoystick/commit/929205fe15ee080e9dfa971a7e6fd7bbb2961c77))
* **settings:** stop clipping text at large font scales ([2a3bddc](https://github.com/shortcuts/locationjoystick/commit/2a3bddcc419ecc139535b2333ccef8f82d54024f))
* **widget:** confirm delete in a Popup, not a Dialog ([159f1ce](https://github.com/shortcuts/locationjoystick/commit/159f1cecdf23530f28d49ccbf633269b51b978c2))
* **widget:** rename favorite and route in a Popup, not a Dialog ([7ce5132](https://github.com/shortcuts/locationjoystick/commit/7ce5132e1a1a5eb93927ad783f755475e21e8bfd))

## [1.5.0](https://github.com/shortcuts/locationjoystick/compare/v1.4.1...v1.5.0) (2026-12-11)


### Features

* **favorites:** select mode to move several favorites into a group ([9b9baf4](https://github.com/shortcuts/locationjoystick/commit/9b9baf47f5ea8a009d4b4da4fc74b778012cea6c))
* **i18n:** add Korean localization ([#131](https://github.com/shortcuts/locationjoystick/issues/131)) ([92d413b](https://github.com/shortcuts/locationjoystick/commit/92d413bf5ae28bdca16f29e14cb809c42e504002))
* **joystick:** add new design ([232fc3e](https://github.com/shortcuts/locationjoystick/commit/232fc3e100d3f0529179b1d7340bbf372056a254))
* **map:** show ETA beside speed and in the widget chip ([023cdec](https://github.com/shortcuts/locationjoystick/commit/023cdecc2aa1d4a065e4f3cea9f309054d2cd85f))
* **reconnect:** save no-control search crops in debug builds ([7384235](https://github.com/shortcuts/locationjoystick/commit/73842351aacf3cab20bd95bcd35566b87ffcd596))
* **settings:** Backup and transfer card replaces the overflow menu ([8cfb833](https://github.com/shortcuts/locationjoystick/commit/8cfb8334928a6bd9de8db0ade874a3b7abb7746d))
* **ui:** allow hiding cooldown hints ([c0b2224](https://github.com/shortcuts/locationjoystick/commit/c0b222414b0c63bf760dcc672d44b03c0207dc91))


### Bug Fixes

* **favorites:** a row tap always opens the target sheet ([c3551cb](https://github.com/shortcuts/locationjoystick/commit/c3551cb9c0f2f3356a6742f09314eacac981e803))
* **favorites:** confirm before clearing history ([f19bcc9](https://github.com/shortcuts/locationjoystick/commit/f19bcc9515d14bc70d4ffd8ed169e8bf610fd460))
* **favorites:** drag rows and groups only after a long press ([0d56fb3](https://github.com/shortcuts/locationjoystick/commit/0d56fb38c3e8169b892b9d069284188ea72b7af3))
* **favorites:** drop the small home toggle from the Favorites row ([3e13a48](https://github.com/shortcuts/locationjoystick/commit/3e13a487a9ea6273ad6c11a6c1dedd9ad091e7f3))
* **favorites:** render picker rows through LjListItemCard ([d9e6da7](https://github.com/shortcuts/locationjoystick/commit/d9e6da7749e60e4dad5ca8edcc3852380a6ea885))
* **favorites:** show why add and edit refuse to save ([c0ec32e](https://github.com/shortcuts/locationjoystick/commit/c0ec32e56fcebc1b4f810f659f252b7fd1b0f049))
* **favorites:** warn before a group rename merges, mark the current group ([b926370](https://github.com/shortcuts/locationjoystick/commit/b9263709c48b2c2516baf4dbb1630b8144cc2d1d))
* **group:** confirm before leader leaves group or regenerates API key ([1ca9f9a](https://github.com/shortcuts/locationjoystick/commit/1ca9f9a1745300c293384c79deb3d3f11486dd35))
* **groups:** scroll the move-to-group list ([a9ad61e](https://github.com/shortcuts/locationjoystick/commit/a9ad61ec11ce1e498e5e5ca071408818158a5349))
* **import:** read GPS Joystick routes whose coordinates span several B+tree leaves ([c52e69a](https://github.com/shortcuts/locationjoystick/commit/c52e69a21784b9f08273c704f201fe370ea4d737))
* **joystick:** hit-test the move handle as a circle outside the stick ring ([e5c39d9](https://github.com/shortcuts/locationjoystick/commit/e5c39d94f880fe1d48b89aeb91473f08666954b7))
* **map:** Clear map no longer stops a walk ([10b0f34](https://github.com/shortcuts/locationjoystick/commit/10b0f34a1eac74ad63e44425cd12dd957b9e33f6))
* **map:** fold FAB buttons into a More menu when the screen is too short ([9512116](https://github.com/shortcuts/locationjoystick/commit/9512116b0ec97fd9e4cc3d76f339026264cd69c3))
* **map:** keep road-walk button labels while loading ([4e9e345](https://github.com/shortcuts/locationjoystick/commit/4e9e34510f7b2fd02eb64ddbff13e87dcf4335da))
* **nav:** keep favorites and routes screens on app switch ([72bb682](https://github.com/shortcuts/locationjoystick/commit/72bb6820f7ed546a36822aeed5679a49f87a6b9a))
* **onboarding:** wrap help links and number the step by first open card ([2765863](https://github.com/shortcuts/locationjoystick/commit/27658638b092e77056e699a72f2ceaa085709a34))
* **reconnect:** raise failed-tap budget to 3 from the measured prompt count ([e493248](https://github.com/shortcuts/locationjoystick/commit/e49324894ed6e14b45863a83d1fcf81efb921b2f))
* **reconnect:** read an OFF ball whose upper half merges into the map ([169f22d](https://github.com/shortcuts/locationjoystick/commit/169f22d45be326acecf3bcddefbc9c0bce927b73))
* **reconnect:** scripted adapter toggle keeps the proof running ([c878b87](https://github.com/shortcuts/locationjoystick/commit/c878b87b6fda25f3e1dc4d726dffd38279e62c7b))
* **reconnect:** shorten not-found and unknown-foreground notices ([a1b60ed](https://github.com/shortcuts/locationjoystick/commit/a1b60eda0a1dea660bc46109546846877bfb6a43))
* **release-smoke:** pin one device when several are attached ([9c32afd](https://github.com/shortcuts/locationjoystick/commit/9c32afd137b54585e02c81aa45e94589b3f0884e))
* **routes:** confirm before the route creator discards placed stops ([792ef87](https://github.com/shortcuts/locationjoystick/commit/792ef87fd9b3d487f914cba49039fb9df25930af))
* **routes:** give each add-route option its own icon ([4cded6c](https://github.com/shortcuts/locationjoystick/commit/4cded6c4011f1e81611276fc85829ddaaaeae31f))
* **routes:** localise waypoint count and distance in route rows ([86e9212](https://github.com/shortcuts/locationjoystick/commit/86e921220a7d3c352b053de9d231f204981c9669))
* **routes:** one stop order and style, two taps to stop a replay ([8ec2b02](https://github.com/shortcuts/locationjoystick/commit/8ec2b023929d3bc43bf583fbefa9b1ee01e8f677))
* **routes:** undo waypoint removal, save name on exit, confirm empty-route delete ([f4e61d1](https://github.com/shortcuts/locationjoystick/commit/f4e61d113702bf4a96d77bb8685331477b971a4a))
* **ScreenAccessibilityService:** prevent stuck closed ([6b7b090](https://github.com/shortcuts/locationjoystick/commit/6b7b090a069e68487487a76071b65c09c93e802c))
* **settings:** stack import choices and name what Replace deletes ([53a0621](https://github.com/shortcuts/locationjoystick/commit/53a0621831df899dc81beea2df7a93117823d8b0))
* **sort-menu:** show Custom order after a drag ([f9cf3ce](https://github.com/shortcuts/locationjoystick/commit/f9cf3cee5534336b2801e7ae2064418722a30d4a))
* **top-bar:** size bar to content so actions and title keep their width ([0594547](https://github.com/shortcuts/locationjoystick/commit/0594547cfdf84b2cc90f2f52647b6bc07b510cba))
* **ui:** drop Danger label from overflow menus, keep divider ([a54940f](https://github.com/shortcuts/locationjoystick/commit/a54940f955d129b46ff5ca161bb6feb8f399a6ff))
* **widget:** expose a click action on the app icon for TalkBack ([c073b6c](https://github.com/shortcuts/locationjoystick/commit/c073b6caedd2abf38a12501a2f29b58c9e38d376))

## [1.4.1](https://github.com/shortcuts/locationjoystick/compare/v1.4.0...v1.4.1) (2026-12-02)


### Bug Fixes

* **updated:** display changelog ([8a8a69f](https://github.com/shortcuts/locationjoystick/commit/8a8a69f6aef1083a059978f2f6a079741cb35020))

## [1.4.0](https://github.com/shortcuts/locationjoystick/compare/v1.3.0...v1.4.0) (2026-12-02)


### Features

* **groups:** remember collapsed groups across visits ([04de910](https://github.com/shortcuts/locationjoystick/commit/04de910ae796aa4cd079f817a8303a3a35d84c53))
* **routes:** edit a saved route on the map ([6959c9e](https://github.com/shortcuts/locationjoystick/commit/6959c9e0c0d3a38653dbf71a937b37eca8c80cee))
* **settings:** resume spoofing on teleport while the widget is paused ([b9e8a5d](https://github.com/shortcuts/locationjoystick/commit/b9e8a5da5ca8a635690eca1e4325b5edd13212be))


### Bug Fixes

* changelogs linter ([47a723f](https://github.com/shortcuts/locationjoystick/commit/47a723fd528c7ac0f698b5523f9a89f7257b9745))
* **joystick:** drag only from the grip, snap locked stick to centre ([355b79e](https://github.com/shortcuts/locationjoystick/commit/355b79e693242e59350f8fbb1e263a12d51fc8d8))
* **paste:** keep list scroll from dragging the paste sheet ([1a31a27](https://github.com/shortcuts/locationjoystick/commit/1a31a2741c2e9274ad75b337a7867e110ef0345b))
* **reconnect:** read a connected accessory under the reward pill ([e7bc755](https://github.com/shortcuts/locationjoystick/commit/e7bc755707d45339dcfe5ead215910333062fea7))
* **routes:** prevent import failure regressions ([c07ae58](https://github.com/shortcuts/locationjoystick/commit/c07ae58a1cf9212ef717a45a50b47f0b96f87c9c))

## [1.3.0](https://github.com/shortcuts/locationjoystick/compare/v1.2.1...v1.3.0) (2026-11-30)


### Features

* **control-api:** add adb broadcast commands for group setup and reconnect ([428d1ab](https://github.com/shortcuts/locationjoystick/commit/428d1ab23bdf9fe0d44eb061a11de0a1476ad235))
* **control-api:** add long-poll events endpoint for state changes ([f7434a3](https://github.com/shortcuts/locationjoystick/commit/f7434a3d42c4ff07b8c48c532c98baab894f39cc))
* **control-api:** report last reconnect check and reopen gate after keyboard ([31a0771](https://github.com/shortcuts/locationjoystick/commit/31a0771c5eb4ac13bb227a8565af68a9b26e4b33))
* **control-api:** report metres moved since spoofing started ([f6de163](https://github.com/shortcuts/locationjoystick/commit/f6de16309aeebee790fe56059a4b89a8be9751f0))
* **control-api:** report roam progress and end reason in state ([caf6f40](https://github.com/shortcuts/locationjoystick/commit/caf6f403f7bcd80f6e6d700ef8f65987ed247795))


### Bug Fixes

* **control-api:** answer slow requests and wait for idle on stop ([90d2091](https://github.com/shortcuts/locationjoystick/commit/90d20919a33d2b0668545f4f27c28574a446b9bf))
* **cooldown:** count the wait from the live position and the last step ([4993101](https://github.com/shortcuts/locationjoystick/commit/499310122456507192f66749fa03ae11fd9ffc19))
* **routes:** keep feeding mock GPS and clear the active route when a route ends ([b68ef1c](https://github.com/shortcuts/locationjoystick/commit/b68ef1c9f6cbae94598c0f9141d69c381505a5f6))

## [1.2.1](https://github.com/shortcuts/locationjoystick/compare/v1.2.0...v1.2.1) (2026-11-28)


### Bug Fixes

* **cooldown:** count only positions the game saw ([5432fc8](https://github.com/shortcuts/locationjoystick/commit/5432fc856d038a18d175c65e18e47b2fffeb4cda))

## [1.2.0](https://github.com/shortcuts/locationjoystick/compare/v1.1.1...v1.2.0) (2026-11-27)


### Features

* **api:** expose teleport cooldown and stop time before a jump ([a2aad71](https://github.com/shortcuts/locationjoystick/commit/a2aad71e467772a87bc9f2288e7931e158d408ac))
* **map:** draw a freehand line on the map and floating map ([e18d817](https://github.com/shortcuts/locationjoystick/commit/e18d81782ace5b1def9c0da93190d6abbcf07693))
* **map:** show standing teleport cooldown countdown and finish time ([a00093a](https://github.com/shortcuts/locationjoystick/commit/a00093ab7d52353d1b9a6f4ddccb342a0b78fe44))
* **privacy:** let the app and its copy update themselves from GitHub ([420999d](https://github.com/shortcuts/locationjoystick/commit/420999d22adb3b39b767215517dffc77879008a2))
* **widget:** add drag handle to resize the floating map ([c248715](https://github.com/shortcuts/locationjoystick/commit/c248715501f7b59b665c6079af1053c8ea7c6259))
* **widget:** add optional pause/resume button to the floating widget ([ce700a9](https://github.com/shortcuts/locationjoystick/commit/ce700a96d835c42df09a6656948c4ef0e7c944c7))
* **widget:** add visible Capture button, drop paste long-press shortcut ([f7e22f8](https://github.com/shortcuts/locationjoystick/commit/f7e22f8783942b28a603ce5756aa0f7c2c042c6b))
* **widget:** drop the panel Stop button, keep Pause ([3b589bf](https://github.com/shortcuts/locationjoystick/commit/3b589bf2a6d75ef90b562037aa865278c71b293b))
* **widget:** make every widget and floating map shortcut configurable ([06dcdf5](https://github.com/shortcuts/locationjoystick/commit/06dcdf56c32284d6a604ac78a2568a07a8d45844))
* **widget:** replace long-press pause/stop popup with panel buttons ([275d387](https://github.com/shortcuts/locationjoystick/commit/275d387b95339334a704b1d3cf489b745d54ff59))


### Bug Fixes

* **docs:** move the pause button changelog entry to 1.1.2 ([fbae2ee](https://github.com/shortcuts/locationjoystick/commit/fbae2ee4eb040cc3517660c108425e54879a4a2a))
* **location:** store the keep-widget flag before park tears down ([97538b6](https://github.com/shortcuts/locationjoystick/commit/97538b61857661e5cf29b7ede50003767003b114))
* **map:** keep the true end point of a capped drawn line ([8131262](https://github.com/shortcuts/locationjoystick/commit/8131262acddaa7e7e75e7557f69fc128d9dd5d39))
* **map:** keep the walk line when a walk replaces a walk ([e78eb0a](https://github.com/shortcuts/locationjoystick/commit/e78eb0a361e2bc9ec9c7f9e36b99dbf49d7de73f))
* **routes:** raise GPX route cap to 10,000 points ([dcf8fa7](https://github.com/shortcuts/locationjoystick/commit/dcf8fa7cac1aa8d64acb1ea7fd6db8a772d2efc9))
* **scripts:** screenshot script installs the app, closes the What's new chip, rejects ambiguous devices ([6eb6993](https://github.com/shortcuts/locationjoystick/commit/6eb6993e1c9f562542f2064ea020da0f59407458))

## [1.1.1](https://github.com/shortcuts/locationjoystick/compare/v1.1.0...v1.1.1) (2026-11-17)


### Bug Fixes

* **location:** hold wake lock only while moving ([d0448d4](https://github.com/shortcuts/locationjoystick/commit/d0448d4000f7b74e8be07726a571d598d8c37245))
* **location:** release wake lock while an engine is paused ([8bb454f](https://github.com/shortcuts/locationjoystick/commit/8bb454fc3a6b18af552940a29abe6d0fbcdeadb9))
* **map:** use MapLibre OpenGL ES artifact ([01be6d5](https://github.com/shortcuts/locationjoystick/commit/01be6d5268e0ab038ab684bd4912e9aaa9311e77))

## [1.1.0](https://github.com/shortcuts/locationjoystick/compare/v1.0.2...v1.1.0) (2026-11-17)


### Features

* **control-api:** GET position falls back to saved then real location while spoofing is off ([c9d62cb](https://github.com/shortcuts/locationjoystick/commit/c9d62cb3124b5fd2d05fd11b3cb37773cb6c8cef))
* **control-api:** GET search route and commit suffix on debug versionName ([877ff71](https://github.com/shortcuts/locationjoystick/commit/877ff71199f32ec3138c154f45327294ef8ba6e6))
* **control-api:** list each follower's state in leader status ([06ba1cb](https://github.com/shortcuts/locationjoystick/commit/06ba1cb7c8630cdd77aac6cf1449604deb7ee397))
* **external-teleport:** disabled exported shim for the Pokemod teleport command ([7b5b871](https://github.com/shortcuts/locationjoystick/commit/7b5b871ae633a45c4522202c863ba8d15928af57))
* **group-sync:** follower mirrors the leader's route, roam and walk ([7e0592f](https://github.com/shortcuts/locationjoystick/commit/7e0592f38ce4941cc0148b2d492555a1fbe79795))
* **privacy-mode:** clone drops the teleport shim intent filters ([f0eae56](https://github.com/shortcuts/locationjoystick/commit/f0eae56330a00399cd271416a05371d739e7e07b))
* **privacy:** add clone builder for the github flavor ([187d997](https://github.com/shortcuts/locationjoystick/commit/187d99782e56f6f4ee9a06102c6dec4bebb8403e))
* **privacy:** add Privacy Mode settings flow, install and wiki page ([2c4c887](https://github.com/shortcuts/locationjoystick/commit/2c4c88789d5002bc0a9d155a99090cc251735e44))
* **privacy:** clone drops original link filters and shifts icon glyph hue ([319598b](https://github.com/shortcuts/locationjoystick/commit/319598b840751e9d1d0a95aa876b1dc60b76c0cd))
* **settings:** reset real GPS A-GPS data on spoofing start ([72f3a9a](https://github.com/shortcuts/locationjoystick/commit/72f3a9af7881103dcd569b6239d23ff3d17b50da))
* **settings:** switch for the Pokemod teleport shim ([3b395a5](https://github.com/shortcuts/locationjoystick/commit/3b395a58f8e7f16986268f326d5bbd0b948cd084))
* **teleport:** show cooldown preview on route start and paste teleports ([9f7b8f8](https://github.com/shortcuts/locationjoystick/commit/9f7b8f827acbe633e8210b2be06d0e7a344541e0))
* **widget:** choose how a Tap to Walk tap moves ([207200e](https://github.com/shortcuts/locationjoystick/commit/207200ee968c47bdbaf50946614fb81c1c84858f))
* **widget:** one reconnect tap per check, two failed taps per outage ([ffd90e3](https://github.com/shortcuts/locationjoystick/commit/ffd90e34f783f2a5bf47a2bd44f67c1159f398a2))
* **widget:** resize floating map by long press and drag, scroll its icon column ([55d057e](https://github.com/shortcuts/locationjoystick/commit/55d057e35e44f7d451dc3674450848a629dd3c14))
* **wiki:** docs layout with right-rail outline and enlargeable screenshots ([024dd6e](https://github.com/shortcuts/locationjoystick/commit/024dd6e4f60bb614720879995311b0ad7c199a3f))


### Bug Fixes

* **location:** count tapped stops in add-next-point chains and show counter on teleport routes ([0768fc8](https://github.com/shortcuts/locationjoystick/commit/0768fc8dd996507fa259917dfbf1727489a4fbba))
* **location:** skip repository start when START is rejected ([557df75](https://github.com/shortcuts/locationjoystick/commit/557df7554b772e4a0518d66b12501c70925bd500))
* **map:** draw the rest of a straight walk to its target ([e514c78](https://github.com/shortcuts/locationjoystick/commit/e514c7881bdb8c8d3061d813e7d5b6cb1bd7fc13))
* **routes:** loop restarts at first stop, walk back is opt-in ([c57f985](https://github.com/shortcuts/locationjoystick/commit/c57f985a05cef169c64806d90ab102471a9a9907))
* **routes:** restart loop closing leg follows roads ([71029ce](https://github.com/shortcuts/locationjoystick/commit/71029cecc5cc53b75e71edbc0d87aefb8febb80f))
* **smoke:** reset DataStore in-process in HiltTestRunner ([981f977](https://github.com/shortcuts/locationjoystick/commit/981f9770859ec2574ca1d4dc1708daf2d2cfd334))
* **tap-to-walk:** improve reliability ([c760169](https://github.com/shortcuts/locationjoystick/commit/c7601698df9e1e3bb3dcd50c2e4fd1a698190dc4))
* **widget:** dismiss tap to walk chooser after a move ([c010793](https://github.com/shortcuts/locationjoystick/commit/c0107931e80340ed6ecf4d5633cba1164b01c9d1))
* wiki tests ([f829096](https://github.com/shortcuts/locationjoystick/commit/f829096327da9b7a12f405a756bae932c055439e))


### Performance Improvements

* **model:** cheaper phase correlation, same output ([bad115a](https://github.com/shortcuts/locationjoystick/commit/bad115a8972e97666f9b55e3f925b23014f5aa66))

## [1.0.2](https://github.com/shortcuts/locationjoystick/compare/v1.0.1...v1.0.2) (2026-11-05)


### Bug Fixes

* **build:** pin KSP to 2.3.12 to stop silently dropped Hilt code ([1c8ab63](https://github.com/shortcuts/locationjoystick/commit/1c8ab635327e8709c6ff920d4067b76000817e96))

## [1.0.1](https://github.com/shortcuts/locationjoystick/compare/v1.0.0...v1.0.1) (2026-11-05)


### Bug Fixes

* **wiki:** theme DocSearch box with wiki tokens in both schemes ([9200052](https://github.com/shortcuts/locationjoystick/commit/92000522338f382ab42850757ead8baa0ed5d839))

## [1.0.0](https://github.com/shortcuts/locationjoystick/compare/v0.27.0...v1.0.0) (2026-11-04)


### Features

* **bench:** detect feet pixel from walked legs, relative band grid, horizon refit ([2914bcf](https://github.com/shortcuts/locationjoystick/commit/2914bcf3fa408a328467735e895d5e406d836c38))
* **bench:** detect feet pixel from walked legs, relative band grid, horizon refit ([ce9cd3a](https://github.com/shortcuts/locationjoystick/commit/ce9cd3a4da5e97027b74278681f7c310297f560d))
* **bench:** resolve serial and scale bench to screen size ([a07ef22](https://github.com/shortcuts/locationjoystick/commit/a07ef222ffd67d64a9300cf4b58f8b6854039e4c))
* **bench:** road and water chamfer heading search, entry B result ([a5a3259](https://github.com/shortcuts/locationjoystick/commit/a5a3259378f279f667ecb78eb8a1894cf4488420))
* **bench:** skip ambiguous patch matches, record Pixel 7 trial ([1367659](https://github.com/shortcuts/locationjoystick/commit/1367659e62027282aa18e02e3f4fcb1a1a15e2ad))
* **capture:** pick launch app from an icon list, preselect the path's game ([6edf291](https://github.com/shortcuts/locationjoystick/commit/6edf291da9357e85e617c85ae8934cb98fb036cc))
* **compass:** show Accessibility disclosure on first Map arrival with Accept/Decline/Skip ([3612c2e](https://github.com/shortcuts/locationjoystick/commit/3612c2eb9668df00ea2385f49774eeb1655494dc))
* **designsystem:** add leading icon slot to list item card ([6fd7e13](https://github.com/shortcuts/locationjoystick/commit/6fd7e13733e0cd900dd612a636bc554ad345f6ac))
* **designsystem:** add smMd spacing, pill and sheet shapes ([17d1c9f](https://github.com/shortcuts/locationjoystick/commit/17d1c9f84d7dab57aee5603bb43630b25ae48073))
* **designsystem:** bundle Inter and use tabular figures for numbers ([e04daf5](https://github.com/shortcuts/locationjoystick/commit/e04daf51eaf70713c38e5c07164d47d3a0284f32))
* **designsystem:** LjAlertDialog wrapper, 12dp badges and overlay chrome, Lj buttons in guided step card ([a661b2c](https://github.com/shortcuts/locationjoystick/commit/a661b2c5212063707b3f4e7c2d886395935319b1))
* **designsystem:** pill shape for buttons and segmented control ([cb3c601](https://github.com/shortcuts/locationjoystick/commit/cb3c601cd6e3cfe4d6b1e92ea02562d2062b74ef))
* **designsystem:** quiet utility tokens - 4-20dp radii, semibold type, hairline borders replace shadows ([c4571a4](https://github.com/shortcuts/locationjoystick/commit/c4571a496f2e717c31cf9e026139697e7bab5c68))
* **designsystem:** restyle shared components - hairline cards, 8dp buttons, flat top bar, LjModalBottomSheet ([3cc98db](https://github.com/shortcuts/locationjoystick/commit/3cc98db392a68e4fb36a26069b524c4468a5ae46))
* **disclosure:** one panel per section; port clearer wording to zh ([6717ee8](https://github.com/shortcuts/locationjoystick/commit/6717ee812210d3b52d7eff8547e07b3e01edc0c3))
* **disclosure:** structure accessibility disclosure for readability ([930fcb5](https://github.com/shortcuts/locationjoystick/commit/930fcb523d3b561daba5796ef2c27508c53f1488))
* **favorites,routes:** group saved lists, add sort modes and DB schema 7 ([ec3d78f](https://github.com/shortcuts/locationjoystick/commit/ec3d78f7e985a5e5088563fa43f89840ea398f35))
* **favorites:** add teleport history sheet ([97073c0](https://github.com/shortcuts/locationjoystick/commit/97073c05b44283ad54c16fe20caca60ae9ceaac9))
* **favorites:** offer teleport or walk when tapping a favorite ([67df91c](https://github.com/shortcuts/locationjoystick/commit/67df91c20031be21b98ff910ea5ade1eff5965f0)), closes [#112](https://github.com/shortcuts/locationjoystick/issues/112)
* **favorites:** pin last known real position to the favorites list ([de40d6a](https://github.com/shortcuts/locationjoystick/commit/de40d6a5ba8cd2bf4e7bfc4fb94b0b0bcd9ce9f8))
* **group:** list every nearby group in Group Sync ([b2c3d2b](https://github.com/shortcuts/locationjoystick/commit/b2c3d2b117aa7b61f0d4317ef4b0c407cb21526f))
* **group:** offer one-tap Join for a leader found on the network ([63281dc](https://github.com/shortcuts/locationjoystick/commit/63281dcf8e24f492c9de752601bdaa248c8928e7))
* **location:** mock network and fused providers beside gps ([d0641f1](https://github.com/shortcuts/locationjoystick/commit/d0641f1f6445e065111bbd1828d92fa95a9899c3))
* **map:** add Satellite (Sentinel-2) map source ([9e3a291](https://github.com/shortcuts/locationjoystick/commit/9e3a291a2802d92ef50e862092034f8f1fdf0c79))
* **map:** drop share FAB from the map column ([7cae39f](https://github.com/shortcuts/locationjoystick/commit/7cae39fd0f8e9ecd098600f49687a314a5ce8459))
* **map:** quiet-utility map overlays and sheets, live speed strip ([91434e3](https://github.com/shortcuts/locationjoystick/commit/91434e34d99a865e1b4efa28ae110f0b1128c900))
* **map:** share icon copies coordinates or shares link ([a9d54d8](https://github.com/shortcuts/locationjoystick/commit/a9d54d88c333c8a414e8ee1ad1213ab9b3a86f55))
* **model:** FeetDetector pure-Kotlin feet pixel with bench goldens ([de664b7](https://github.com/shortcuts/locationjoystick/commit/de664b7a7dab9ccbc38288839255810a5670e698))
* **model:** frame flow, static-content cleanup and perspective ground fit in pure Kotlin ([6abf7ad](https://github.com/shortcuts/locationjoystick/commit/6abf7ad58e52362cffdfa4551959261e1d054194))
* **model:** GroundMap perspective pixel-to-ground mapping with bench goldens ([b22c3af](https://github.com/shortcuts/locationjoystick/commit/b22c3afa8c4aa64e239429b9c3f14d0e867f35de))
* **onboarding:** path picker as last step, compass card moves there ([ea5ed70](https://github.com/shortcuts/locationjoystick/commit/ea5ed70c7df513d0daace130d39f3151cdebf654))
* **onboarding:** show accessibility disclosure first on fresh install ([6b91830](https://github.com/shortcuts/locationjoystick/commit/6b9183000c18701b1ba299f5135d59d81ed0a571))
* **reconnect-tap:** add control detector with night-map fixtures ([2b8e814](https://github.com/shortcuts/locationjoystick/commit/2b8e814118fc989475eb63adeecb49a4d0b0d3c9))
* **reconnect-tap:** add make reconnect-matrix for the full unattended proof, drive block c via adb keyevents ([3564fd7](https://github.com/shortcuts/locationjoystick/commit/3564fd78ded5e9036b56f51483a2d464e0967558))
* **reconnect-tap:** add reliability matrix harness ([01426ec](https://github.com/shortcuts/locationjoystick/commit/01426ecad7b3ecae8dc7c4658bf27190b88e6cbe))
* **reconnect-tap:** auto-pick device and companion in the matrix script ([fad6630](https://github.com/shortcuts/locationjoystick/commit/fad66309895754908b360255ee3456da581ee904))
* **reconnect-tap:** automate reconnect matrix cycles ([8a7f4cd](https://github.com/shortcuts/locationjoystick/commit/8a7f4cdadf88604885485520efd1125e70a85bf0))
* **reconnect-tap:** check every minute, every 10 s in debug builds ([46a4e3f](https://github.com/shortcuts/locationjoystick/commit/46a4e3f16c56aae53b83272c3d8b329d98e126c9))
* **reconnect-tap:** log control reads and taps ([fe5cb88](https://github.com/shortcuts/locationjoystick/commit/fe5cb88da32a71dfe03d06c82799f95c46770454))
* **reconnect-tap:** periodic gated reconnect tap via accessibility gesture ([d1235b1](https://github.com/shortcuts/locationjoystick/commit/d1235b1726b39a359f40e2554391d87bcb53ace1))
* **reconnect:** back off failed checks up to 5 minutes ([97432dc](https://github.com/shortcuts/locationjoystick/commit/97432dc58d0b6511e11dc8f134fb9f0ff8c97733))
* **reconnect:** back off taps within a run and between failed runs ([b539e69](https://github.com/shortcuts/locationjoystick/commit/b539e6958b59f8acce7137633f5d5bd59f913dd2))
* **reconnect:** notify after 3 consecutive failed reconnect runs ([a6db169](https://github.com/shortcuts/locationjoystick/commit/a6db1693a134285df11794a8209c7ca1035122ef))
* **reconnect:** notify once per streak when game is in front but control not found ([7a40232](https://github.com/shortcuts/locationjoystick/commit/7a4023248aac7bae26629ac2d784a8430198b001))
* **reconnect:** show last check status under the Reconnect switch ([dce1606](https://github.com/shortcuts/locationjoystick/commit/dce1606588ab87c04276b5395c7c38a09679f9b6))
* **roaming:** configurable planting ring spacing ([3a22af9](https://github.com/shortcuts/locationjoystick/commit/3a22af979c5c55c58e47851c20ca161f35a5eae1))
* **roaming:** planting expand-only option ([45fdd48](https://github.com/shortcuts/locationjoystick/commit/45fdd481869c0e00d2285a71ea3a1294f7668599))
* **routes,favorites:** quiet-utility restyle - LjModalBottomSheet, Lj buttons, flat FAB, hairline picker rows and Group cards ([6711a8e](https://github.com/shortcuts/locationjoystick/commit/6711a8e7dc4868ee5ac7b36ceaca62d4c06191e2))
* **routes:** add favorite as stop from route creator picker ([94f5973](https://github.com/shortcuts/locationjoystick/commit/94f5973e9b78a9aa69e9900e488d5b4b58d9d9ce))
* **routes:** collapse start sheet and remember last options ([9850bd0](https://github.com/shortcuts/locationjoystick/commit/9850bd05cd66959df1f5e91a482108c70b121922))
* **routes:** loop walks back and forth instead of restarting at the start ([e1dc4a2](https://github.com/shortcuts/locationjoystick/commit/e1dc4a287e3b32355175b0b3a3f58b112e5a80ac))
* **routes:** planting as a per-route setting on any route style ([2fa42a0](https://github.com/shortcuts/locationjoystick/commit/2fa42a0202e5120a0c4130662b07f7acda6ea6e9))
* **routes:** planting circle radius as a user setting ([916be33](https://github.com/shortcuts/locationjoystick/commit/916be33ced60b0a7629a82e5b70828bf9de55aea))
* **routes:** teleport build mode in paste-coordinates route builder ([5718bf3](https://github.com/shortcuts/locationjoystick/commit/5718bf3402c6eb062d343fa52675dfc4a5cff29f))
* **scripts:** add make accessibility-video for Play demo ([f9b7542](https://github.com/shortcuts/locationjoystick/commit/f9b754201541eca7835651a2279a16a1260f9eb5))
* **search:** offline city search from bundled GeoNames list ([e4f0277](https://github.com/shortcuts/locationjoystick/commit/e4f0277bd28140ca3e3313440d7452c47c8a9c0c))
* **settings:** add guidedPath setting (enum, DataStore, export/import) ([ca25feb](https://github.com/shortcuts/locationjoystick/commit/ca25febd0aefb11557f406ace242b1406906bfdb))
* **settings:** autosave every setting, drop Save flow ([1bcdf06](https://github.com/shortcuts/locationjoystick/commit/1bcdf06d5a372d27cd9af933fa79196e0c0e4592))
* **settings:** collapse hot location and route lists by default ([fab03ea](https://github.com/shortcuts/locationjoystick/commit/fab03ea1e268eade8723ab3c373ef18a9c6e79a5))
* **settings:** game setup switcher in General settings ([aee339b](https://github.com/shortcuts/locationjoystick/commit/aee339bf539314a2e4fa020d5c84e6f210fd7b4e))
* **settings:** give Capture its own hub card and screen ([216507b](https://github.com/shortcuts/locationjoystick/commit/216507b9a88dd2e7c7196b5f220aebb3aea85222))
* **settings:** hide planting, tap to walk and reconnect accessory by guided path ([32d098a](https://github.com/shortcuts/locationjoystick/commit/32d098a1680e38372108db6b73d679c89e19211e))
* **settings:** hint under hub cards points to the menu for export and import ([6b3746a](https://github.com/shortcuts/locationjoystick/commit/6b3746a547c01d7b442b6ee3f0c433beacba24c7))
* **settings:** move Tap to Walk and Reconnect accessory to a Screen helpers page ([416cd64](https://github.com/shortcuts/locationjoystick/commit/416cd640bfe5aee4a5312b550e6dd04af9d4c659))
* **settings:** share screen access block between tap to walk and reconnect ([38e71c4](https://github.com/shortcuts/locationjoystick/commit/38e71c43dd94eec59b91f1a012604ff8757a8ef1))
* **settings:** show Language as a section in General ([7f36ce3](https://github.com/shortcuts/locationjoystick/commit/7f36ce394771ac01a255ea1fc26ffca2b8ad5c33))
* **settings:** skip disclosure dialogs once accepted ([abc35df](https://github.com/shortcuts/locationjoystick/commit/abc35df9c6edf9a4ffc68c1e0c1c8ddd52eff110))
* **settings:** split Menus into Menus + General, quiet-utility section headers and hairline dividers ([1b67fb6](https://github.com/shortcuts/locationjoystick/commit/1b67fb6657d734f646a2c99a3c52932ef867986f))
* **settings:** split Movement & GPS into speeds and Randomness & realism ([dd2a9ce](https://github.com/shortcuts/locationjoystick/commit/dd2a9ce61a8db7d176a5c5bf2f6ffbc901007c63))
* **settings:** start long hot lists collapsed ([fbf85ae](https://github.com/shortcuts/locationjoystick/commit/fbf85ae3d7373138bacc9c91e3ffeca181fab240))
* **tap-smoke:** report unverified, ambiguous and prior-fallback counts ([662714c](https://github.com/shortcuts/locationjoystick/commit/662714c3d0cd3868303fccea2cbc0024f403b105))
* **tap-to-walk:** add bearing registration bench harness ([f970a18](https://github.com/shortcuts/locationjoystick/commit/f970a18885fd09ff02116b759f6d5c6c304607e3))
* **tap-to-walk:** add capture, run and report to bearing registration bench ([57b0a18](https://github.com/shortcuts/locationjoystick/commit/57b0a181bf508d237de6f9217d094ca7b8a67acd))
* **tap-to-walk:** add homography registration to bench ([7167234](https://github.com/shortcuts/locationjoystick/commit/7167234b95e25201ec50d2b07bd1f4db767094d0))
* **tap-to-walk:** add truth_from_annotations homography helper to bearing bench ([70fa88f](https://github.com/shortcuts/locationjoystick/commit/70fa88fbbba4a15f6da0993e0db0a720a354093f))
* **tap-to-walk:** automate bench frame capture with varied zoom, orientation and walked legs ([a51fb31](https://github.com/shortcuts/locationjoystick/commit/a51fb3181feb9fa7ee94de95dbbefa735b0cdcb2))
* **tap-to-walk:** automatic fit from ordinary walks, drop calibration walk ([bf5b405](https://github.com/shortcuts/locationjoystick/commit/bf5b4051c6b7e99492e512683d836b99407e938f))
* **tap-to-walk:** calibration UX in Settings, disclosure and onboarding copy name the periodic screenshot ([10cfb5b](https://github.com/shortcuts/locationjoystick/commit/10cfb5b2be314db91834339cabecf393c03dd17e))
* **tap-to-walk:** calibration walk orchestrator and per-device ground calibration persistence ([c3f724f](https://github.com/shortcuts/locationjoystick/commit/c3f724fe858458725f787c83e9b501672871bf25))
* **tap-to-walk:** drop moves before a mid-walk camera change ([bd860dc](https://github.com/shortcuts/locationjoystick/commit/bd860dc8b6bb12fc6d8434fdfa844a4ff5da3696))
* **tap-to-walk:** keep the stored ground map across weak walks ([9b32b23](https://github.com/shortcuts/locationjoystick/commit/9b32b23c501c581f2646f453de9776faa8f79adf))
* **tap-to-walk:** measure real game-vs-map registration, record no viable method ([1248fa2](https://github.com/shortcuts/locationjoystick/commit/1248fa23e14e1a049335d04694e038edd08699f3))
* **tap-to-walk:** measure the ground map from walk flow, drop the motion fit ([f3e77dc](https://github.com/shortcuts/locationjoystick/commit/f3e77dcc638d2dcaccd390087b6c5af36700e170))
* **tap-to-walk:** multi-leg ground map and on-device tap trials, bar not met (0/4 within 15 m) ([124c2cc](https://github.com/shortcuts/locationjoystick/commit/124c2cc504780d8e58c35006b248f0157b57dae2))
* **tap-to-walk:** perspective ground map from cleaned band flows, offline landing 95-99% within 15 m, on-device taps not rerun ([5897de2](https://github.com/shortcuts/locationjoystick/commit/5897de2a795a21fe5308e48fba772443a286745b))
* **tap-to-walk:** pin ring radii to PokeMiners game master ([db3643f](https://github.com/shortcuts/locationjoystick/commit/db3643ffa7e05f45bd4363bd32279e3f1b462746))
* **tap-to-walk:** probe game camera for orientation cue, none found ([5b99508](https://github.com/shortcuts/locationjoystick/commit/5b99508c7f548ad3e10f96f3b81adc99d8c79f83))
* **tap-to-walk:** prototype motion-calibrated heading in bench, record gate fail ([b49bb0c](https://github.com/shortcuts/locationjoystick/commit/b49bb0ce449f5dda6b0ac618bff96916d5a20ac8))
* **tap-to-walk:** re-measure motion heading against commanded walk bearing, gate still fails ([2f40ea0](https://github.com/shortcuts/locationjoystick/commit/2f40ea0fff30bbd0754b043182e3665ccb53ac83))
* **tap-to-walk:** tap overlay converts through ground map, compass read removed ([86a05c6](https://github.com/shortcuts/locationjoystick/commit/86a05c6a67addf17e76724f636ad6dfbbc5fa41a))
* **widget:** notify when reconnect stays paused on a closed gate ([1d800a6](https://github.com/shortcuts/locationjoystick/commit/1d800a65343787c7bcf2cd5a1689a619a61fc994))
* **widget:** show roaming preview on read-only map ([23e6723](https://github.com/shortcuts/locationjoystick/commit/23e67233e642cd7454f30b9953bdbf86fb27f29a))
* **wiki:** add landing hero with Install on Google Play pill and phone screenshot ([c037dc3](https://github.com/shortcuts/locationjoystick/commit/c037dc3479878c01d8b57746b4ec75c3a33de164))
* **wiki:** pill buttons and rhythm-aligned spacing in style.css ([335aa8e](https://github.com/shortcuts/locationjoystick/commit/335aa8eb80651b8b3b97f25163b0fa34405b0e7a))
* **wiki:** self-host Inter for wiki text ([7af28a5](https://github.com/shortcuts/locationjoystick/commit/7af28a5559c327fe84502f201ee8d14efce7deb9))
* **wiki:** show h2 only in sidebar outline ([dc605b4](https://github.com/shortcuts/locationjoystick/commit/dc605b400a9e80e5fb09d5cf23de4132db5bee67))


### Bug Fixes

* **a11y:** back arrow announces Navigate up, not Open navigation menu ([d5a97dd](https://github.com/shortcuts/locationjoystick/commit/d5a97ddd950d4225f4c89f5f6e9a0b545d15188d))
* **a11y:** expose widget route and roaming state and completion dot to TalkBack ([14d0f85](https://github.com/shortcuts/locationjoystick/commit/14d0f858daaf12d93ab52ae37877cf1e44c41af2))
* **a11y:** raise dark onError contrast to AA ([5b408b2](https://github.com/shortcuts/locationjoystick/commit/5b408b29f5f813a1671d3d251ec104582a6aff64))
* **api:** clamp route start delay to UI range ([533fddf](https://github.com/shortcuts/locationjoystick/commit/533fddf372f2dd2532c2af1f0dff068e68cd3fff))
* **autofit:** cancel stops running fit and makeRoom takes the buffer lock ([50a4eac](https://github.com/shortcuts/locationjoystick/commit/50a4eaced1f12bb32731228b82bc9113a3f20699))
* **autofit:** canLearn requires capture allowed ([f410623](https://github.com/shortcuts/locationjoystick/commit/f410623207e76054434c59d7e53076b714b29409))
* **autofit:** delete spool of a leg whose analysis throws ([aeb5b43](https://github.com/shortcuts/locationjoystick/commit/aeb5b4320b2c0eeb33005e1676192d25ca2ed479))
* **autofit:** keep spool frames paired with segmenter samples ([b2b0d69](https://github.com/shortcuts/locationjoystick/commit/b2b0d691e3dfa540e43bd28a33986e657d7a5a30))
* **autofit:** launch learning job ATOMIC so a early cancel reaches Idle ([c177316](https://github.com/shortcuts/locationjoystick/commit/c177316b7e2b16bce5b629775f84ed81927eee81))
* **autofit:** reject non-finite and noisy ground map fits ([25db2c6](https://github.com/shortcuts/locationjoystick/commit/25db2c698cbb479d28ab814653da73e090eba363))
* **autofit:** update pending counter atomically ([ebc8c61](https://github.com/shortcuts/locationjoystick/commit/ebc8c61859ff47a544e5cfde4c8a6fad8136ee18))
* **bench:** reject perspective fit from a static screen ([bd8990c](https://github.com/shortcuts/locationjoystick/commit/bd8990c067654fd3a62b453866d2740cd4b3e7a9))
* **capture:** confirm before clearing collected points ([fe4845c](https://github.com/shortcuts/locationjoystick/commit/fe4845cff8aa6129ae82c505aeef09bc01f3b539))
* **compass:** show Accessibility disclosure in onboarding, not on the Map ([6b74fe1](https://github.com/shortcuts/locationjoystick/commit/6b74fe1898635ed9006297af9a0fa5f6b0241a8b))
* **control-api:** validate roam inputs, serialize joystick holds, cap request headers ([48cf622](https://github.com/shortcuts/locationjoystick/commit/48cf622fe38eb85666d658af65a43c7ff770e54a))
* **data:** load hot lists off the main thread ([864607d](https://github.com/shortcuts/locationjoystick/commit/864607dcf70f95c98ae66eea966bc578bb7f40ff))
* **designsystem:** 48 dp drag handles and move up/down actions in grouped lists ([02d9930](https://github.com/shortcuts/locationjoystick/commit/02d99302aef0a692b922fc65eea3f7f57776e020))
* **designsystem:** theme colors for segmented control and roaming title ([65ade95](https://github.com/shortcuts/locationjoystick/commit/65ade952703c72f7f882fd53ba6c9eaeebb6da9d))
* **disclosure:** name calibration screenshots, fix handling wording ([472dba9](https://github.com/shortcuts/locationjoystick/commit/472dba977b909d8fb5fdc8b24f05036b460cc0e7))
* **disclosure:** pin accept/decline buttons, scroll only the body text ([55a1423](https://github.com/shortcuts/locationjoystick/commit/55a14234cf32768b80f24df7a240c4010fc3f57a))
* **disclosure:** state features are off by default and app works when declined ([7ca750a](https://github.com/shortcuts/locationjoystick/commit/7ca750a5928376cf955c4a1c6e8a040d38258a24))
* **drawer:** use constants for website and acknowledgements links ([6da5c78](https://github.com/shortcuts/locationjoystick/commit/6da5c781a3164068801facb384fedd7bee97c173))
* **export:** carry tap to walk, reconnect, theme and other app settings in export/import ([a0af569](https://github.com/shortcuts/locationjoystick/commit/a0af569581058de1dd381fb925fb69f1fbe62fb0))
* **export:** keep drag order of favorites and routes through export and import ([60e1f8f](https://github.com/shortcuts/locationjoystick/commit/60e1f8f044931653179ec02618ebd14ea805928d))
* **favorites:** hide favorite cards when hide-teleport is on and not spoofing ([f69c01c](https://github.com/shortcuts/locationjoystick/commit/f69c01cad63e926370076c89d58f158436823103))
* **favorites:** hide history button while hide-teleport is on ([c8fb1e7](https://github.com/shortcuts/locationjoystick/commit/c8fb1e71e7b93ee4657da3966cacdb4c683ef741))
* **favorites:** open walk sheet for favorites when hide-teleport is on ([74a18dd](https://github.com/shortcuts/locationjoystick/commit/74a18dd81a8eb7631ee140654bf633097b9f4092))
* **fit-monitor:** floor baseline instead of throwing ([056964b](https://github.com/shortcuts/locationjoystick/commit/056964b762a85eac1fba95658bc1a666601fdf8b))
* **group-sync:** cancel follower rediscovery when the user leaves or joins another group ([3397aa9](https://github.com/shortcuts/locationjoystick/commit/3397aa90c03c2b639944cba6aec157b964d0ccad))
* **group-sync:** judge position staleness on the leader's clock ([d6afbc1](https://github.com/shortcuts/locationjoystick/commit/d6afbc1b6e7e721ed1c88c45b9cca37cbf37ebe8))
* **group-sync:** never put a cellular address in the QR, refuse non-LAN peers ([17e9e3a](https://github.com/shortcuts/locationjoystick/commit/17e9e3a0ea465c182ea2ce48a1518ffcc5ebded8))
* **group-sync:** one leader server and one NSD registration, freed in onDestroy ([c4cb935](https://github.com/shortcuts/locationjoystick/commit/c4cb93591daee9a85abc01faaccfd4bd6f9ca197))
* **group-sync:** resume Follow leader after 30s idle ([e55a20e](https://github.com/shortcuts/locationjoystick/commit/e55a20e9200aa033f2fc1b77484e50745ac4633b))
* **group-sync:** stop idle service when leader or paused follower leaves ([40f6433](https://github.com/shortcuts/locationjoystick/commit/40f6433840412058a5b9d0d0a04f04cd014ffb20))
* **guided-paths:** gate reconnect loop and tap to walk crosshair on path ([b38022a](https://github.com/shortcuts/locationjoystick/commit/b38022af976051cd57e26f4f6f523ddb3c9fc5fd))
* **import:** apply backups in one transaction, report insert failures ([ba80283](https://github.com/shortcuts/locationjoystick/commit/ba80283cd2e21d33a6ddb131d8dfe9652ab8e6a9))
* **import:** reject files that are not a backup, cap size, close stream ([4090928](https://github.com/shortcuts/locationjoystick/commit/409092847b5a6610b8e97b144074cf008c0b4070))
* **import:** reject NaN and out-of-range coordinates in GPX and backups ([44434b9](https://github.com/shortcuts/locationjoystick/commit/44434b96cbd4f79c80ed96629beec1b871186fbc))
* **lint:** add modifier param to FeatureRow and GroupHeader ([efe7d4e](https://github.com/shortcuts/locationjoystick/commit/efe7d4e2d1b06ed200b887f7d73c96bc6e952515))
* **lint:** add themed launcher icon, drop legacy and round icons ([6cc2fcb](https://github.com/shortcuts/locationjoystick/commit/6cc2fcb5d314176a6675549a376914c7f4118f69))
* **lint:** resolve locale, state, modifier and resource lint findings ([7e5cb7c](https://github.com/shortcuts/locationjoystick/commit/7e5cb7c076062e0dfb15d19e513445a0e4a04e7b))
* **lint:** suppress or fix manifest, security config and API guard findings ([5fa075f](https://github.com/shortcuts/locationjoystick/commit/5fa075f8da48db0429ce180b40038cfc9a7bf16c))
* **lint:** use LocalResources and LocalWindowInfo in non-overlay composables ([f08aab9](https://github.com/shortcuts/locationjoystick/commit/f08aab9ed1a3b94f5266975fac96d000f943aac1))
* **localization:** translate completion snackbars, QR chooser and GPX import errors ([a1f84b9](https://github.com/shortcuts/locationjoystick/commit/a1f84b9ff963beedebeb9439680ca8e13ebef787))
* **location-links:** geo text queries no longer land on 0,0, one Google Maps host rule ([94394f4](https://github.com/shortcuts/locationjoystick/commit/94394f4bc8666184c77e488c2b80d953d72ccf9c))
* **location:** avoid fixed-rate catch-up in sync cleanup ([49bb7f8](https://github.com/shortcuts/locationjoystick/commit/49bb7f81cba929137943127f31253de6ed506724))
* **location:** copy-on-write active provider list so the update loop and remove cannot collide ([4e4da00](https://github.com/shortcuts/locationjoystick/commit/4e4da00e7ef7da415439015dfd248695a858816a))
* **location:** jitter offset eases toward a shrunken radius instead of snapping ([92138ca](https://github.com/shortcuts/locationjoystick/commit/92138ca48232dd44bc967445e02c1058b0edfb7b))
* **location:** remove a network or fused provider that fails to enable ([5a5ebb4](https://github.com/shortcuts/locationjoystick/commit/5a5ebb4f642763787b8c25b7df15e07d7911368d))
* **location:** start route replay through MockLocationServiceStarter ([8fcd19c](https://github.com/shortcuts/locationjoystick/commit/8fcd19cbf4a0d6a44830ff06bfc114f5e933e67a))
* **location:** stop walk, replay and roaming when service enters ERROR ([32ef4a9](https://github.com/shortcuts/locationjoystick/commit/32ef4a973fc75804d634c4b6b6f69b63a338b7e8))
* **location:** surface service errors to the UI, release wake lock, catch mock-app revocation ([7573072](https://github.com/shortcuts/locationjoystick/commit/7573072f7b9a26d6be5869e93558cd49478fb30c))
* **location:** wrap longitude at antimeridian, persist last location when paused ([206e746](https://github.com/shortcuts/locationjoystick/commit/206e746815f547df126969701f5ce29525cf0398))
* **make:** scope Pixel 5 serial default to reconnect-matrix ([49c0a8b](https://github.com/shortcuts/locationjoystick/commit/49c0a8bba2817ed548275d6fa094bc5d3bae83a2))
* **map:** clear stale planting preview ([ab8619e](https://github.com/shortcuts/locationjoystick/commit/ab8619e27e68ac382ba4381d09d6ad68860ed106))
* **map:** first add-next-point continues walk from current position ([0e4ee1a](https://github.com/shortcuts/locationjoystick/commit/0e4ee1a346c61471edf2d1d6216515c3974acc9e))
* **map:** hide FAB column while a modal sheet is open ([e2dc860](https://github.com/shortcuts/locationjoystick/commit/e2dc8608f9f820d0d42783ecf2210afb6604eb72))
* **map:** keep Routes FAB in place on expand, hide dimmed Roaming FAB ([445faaa](https://github.com/shortcuts/locationjoystick/commit/445faaace2465e12c8cecf0a6edb8ad8a769cfe7))
* **map:** show tap-to-teleport hint only while running ([f7869c5](https://github.com/shortcuts/locationjoystick/commit/f7869c511f89ce8f952ffbd2e7fc33f24b3499da))
* **movement:** resume walks back from the steered position instead of snapping ([834118e](https://github.com/shortcuts/locationjoystick/commit/834118ee8e515e7678567b74cbab4b7e50018b2f))
* **movement:** speed strip and Control API speedMs show speed in every mode ([a11c7b9](https://github.com/shortcuts/locationjoystick/commit/a11c7b911055c82e525d4d167cc00c3e5822c7ff))
* **notification:** keep learning and replay state when a walk tick re-posts ([64d0f27](https://github.com/shortcuts/locationjoystick/commit/64d0f274086ffe8179651e9fd62eeb10bdfa3809))
* **onboarding:** fit mock-app and Tap to Walk descriptions on one line ([5dff876](https://github.com/shortcuts/locationjoystick/commit/5dff876bbebfd176bd55226f95c50b62658d05cf))
* **onboarding:** hide Tap to Walk access card below API 30 ([671a21d](https://github.com/shortcuts/locationjoystick/commit/671a21defbd7498971ac2dcd62447249eb589fe5))
* **onboarding:** open app settings after permanent location denial, guard settings intents ([0928e84](https://github.com/shortcuts/locationjoystick/commit/0928e844c7fdc9b284656a690ca01702994d6dd1))
* **onboarding:** shorten permission descriptions to one line ([829b0bd](https://github.com/shortcuts/locationjoystick/commit/829b0bd54dce28086097bfe1a3bbed378b2068ab))
* **onboarding:** show path picker on cold start with all permissions ([7051fd2](https://github.com/shortcuts/locationjoystick/commit/7051fd20edecc6356ffce6e7a094ba46b2519a92))
* **onboarding:** write the done flag before leaving onboarding ([a28bdab](https://github.com/shortcuts/locationjoystick/commit/a28bdab4b22aae90c5ca512c4a0edf9e7f653165))
* **qr-transfer:** stop export server when share dialog closes during prepare ([96eb24c](https://github.com/shortcuts/locationjoystick/commit/96eb24ca60cd6237a0f882abd8fcd1dd7bbc1c2a))
* **reconnect-tap:** open matrix log after the before-shot, stop only on terminal results ([1768f70](https://github.com/shortcuts/locationjoystick/commit/1768f7005779ba51cf5f43c751f6785f6b2a9af9))
* **reconnect-tap:** poll 5 reads after a tap, retap only if all are off ([8ee8df9](https://github.com/shortcuts/locationjoystick/commit/8ee8df9b7626a7daef349712ca5cfd0080a07210))
* **reconnect-tap:** print live progress from the matrix auto run ([f166ab5](https://github.com/shortcuts/locationjoystick/commit/f166ab589f4396981e3c49b8bb4567f9305de9e7))
* **reconnect-tap:** re-read control after pre-tap pause, never tap on ON ([9f12220](https://github.com/shortcuts/locationjoystick/commit/9f12220b2ba501ea118566c62c99b0c65ad90111))
* **reconnect-tap:** read companion link from Pixel 5 history, disconnect by tapping control ([cbc93f6](https://github.com/shortcuts/locationjoystick/commit/cbc93f668eeed2a7aeb6230c533d0661725f8092))
* **reconnect-tap:** self-locate the control by shape, classify from measured colors ([a96944c](https://github.com/shortcuts/locationjoystick/commit/a96944c32e3aec4251ff3cdea8e83705a1f9fbf5))
* **reconnect:** bound control size by short screen side ([e6d66f0](https://github.com/shortcuts/locationjoystick/commit/e6d66f0203bce57028e4a5153d44a1e22fcef759))
* **reconnect:** catch per-check exceptions so the loop keeps running ([d038ede](https://github.com/shortcuts/locationjoystick/commit/d038ede8d7a7f175c15fc7cdab9655c88a9c6cab))
* **reconnect:** gate checks on screen on and game in foreground ([4da939b](https://github.com/shortcuts/locationjoystick/commit/4da939bd09161dcfe6c8428b11f383403e01f8ce))
* **reconnect:** gate closes while the Tap to Walk overlay is up ([7732e42](https://github.com/shortcuts/locationjoystick/commit/7732e42551dee050d350da47feb04fa4bd87db90))
* **reconnect:** null reads and undelivered taps no longer fail the run; notices re-arm and clear ([01c2547](https://github.com/shortcuts/locationjoystick/commit/01c2547c5fccb96fc09ca20c5d18f744dc48cc6d))
* **reconnect:** open game from paused notice, skip no-op cancels ([6d21cae](https://github.com/shortcuts/locationjoystick/commit/6d21caed511e287246baf9e2b75ea3584fa5e447))
* **reconnect:** read the game's search ring as searching, never tap it ([3767f52](https://github.com/shortcuts/locationjoystick/commit/3767f5254e6f247913e9b29e18ac495579629681))
* **reconnect:** scale tap jitter by the short screen side ([6ad7456](https://github.com/shortcuts/locationjoystick/commit/6ad7456abbe232e622c28d2885b3fd1cee995d98))
* **reconnect:** watch the control 16 s after a tap before failing ([05d0cd3](https://github.com/shortcuts/locationjoystick/commit/05d0cd3ca9876d9035d30a84782598439516ecd1))
* **replay:** route hops restart cooldown clock and bump follower teleport counter ([839e267](https://github.com/shortcuts/locationjoystick/commit/839e2679031cc82888c57109b0fd640be8becca4))
* restore compile after broken wip ports ([910d883](https://github.com/shortcuts/locationjoystick/commit/910d8831142a9d86b4c74735a9c9d18f358f979d))
* restore compile after broken wip ports ([bf54f05](https://github.com/shortcuts/locationjoystick/commit/bf54f055735a32c6dbd06126c1d5a61d514b7fc1))
* restore compile after broken wip ports ([d831cf7](https://github.com/shortcuts/locationjoystick/commit/d831cf7e60bba08c27cd09b9b7193502b72bc186))
* restore compile after broken wip ports ([36c1b9a](https://github.com/shortcuts/locationjoystick/commit/36c1b9a9ed3a26482631657fb97bf043abcd48b9))
* restore compile after broken wip ports ([0080518](https://github.com/shortcuts/locationjoystick/commit/0080518cd02cd03feb6342e3c3dede24b8aded5c))
* restore compile after broken wip ports ([bdddd8b](https://github.com/shortcuts/locationjoystick/commit/bdddd8bb23e9a0fb06454ddd7dc816693484ce59))
* restore compile after broken wip ports ([4bae8e6](https://github.com/shortcuts/locationjoystick/commit/4bae8e651537344c25a36adc52050b83c73331ac))
* restore compile after broken wip ports ([b6e3244](https://github.com/shortcuts/locationjoystick/commit/b6e32449d06a1aa92758d0e7dc35380eaebcaf5d))
* restore compile after broken wip ports ([279ec85](https://github.com/shortcuts/locationjoystick/commit/279ec855a0efa72830d067fe9533fdb5f35fb9ed))
* restore compile after broken wip ports ([6334bd9](https://github.com/shortcuts/locationjoystick/commit/6334bd9dba550d6dfd531a15392c85a2901dd0fe))
* **roaming:** stop roaming before walk-to starts ([c1cd088](https://github.com/shortcuts/locationjoystick/commit/c1cd0886c664959687bfc6b4ce652969d6a72b0a))
* **routes:** escape route name in GPX export ([b4ab325](https://github.com/shortcuts/locationjoystick/commit/b4ab3254154e6f2be23b01c8a6a593ec90e9b382))
* **routes:** hide Planting in route screens on Pokémon Go path ([be50f7d](https://github.com/shortcuts/locationjoystick/commit/be50f7d54cec48deae3887c8c6447a847fb4bb06))
* **routes:** looping route walks its closing leg instead of jumping to the start ([b85963b](https://github.com/shortcuts/locationjoystick/commit/b85963b7313e21e18ac9705364944a56c583117d))
* **routes:** readable teleport delay field on own row in start sheet ([8ea8181](https://github.com/shortcuts/locationjoystick/commit/8ea8181ada4690462d011dbdf531c5ef9711fddb))
* **routes:** saved teleport routes walk when Hide Teleport is on ([0930291](https://github.com/shortcuts/locationjoystick/commit/0930291b3d207cb37730408a76a69fe32aeaf895))
* **routes:** show clamped planting radius after focus loss ([424fadf](https://github.com/shortcuts/locationjoystick/commit/424fadf36235b4c1bc14bfbe75ceb1f75618f7b7))
* **screen-access:** serialize and space all screenshots, crop reconnect reads off main ([e2e5498](https://github.com/shortcuts/locationjoystick/commit/e2e5498460a434a2f41f814a78623c8822dce203))
* **screenshots:** detect Tap to Walk switch state and skip absent dialog ([5cf6722](https://github.com/shortcuts/locationjoystick/commit/5cf672243437fe00f689edc2a54c77c29dbb52f2))
* **screenshots:** detect the accessibility disclosure as onboarding ([ab5f4dc](https://github.com/shortcuts/locationjoystick/commit/ab5f4dcd4951489a6296b368b12ac3e69bfe2303))
* **screenshots:** patch disclosure choice before app launch ([54a59dc](https://github.com/shortcuts/locationjoystick/commit/54a59dcbc4fc122d81c576c7bafe5dff46217acc))
* **screenshots:** renumber path picker step 27 to 26 and refresh gallery ([16c6be1](https://github.com/shortcuts/locationjoystick/commit/16c6be1e7495307956db0ab6b0ed50a5e6d2f515))
* **screenshots:** tap Continue before the path picker on auto-onboarding ([cfa5fac](https://github.com/shortcuts/locationjoystick/commit/cfa5facaec363baa5e1152b6c35a5385a0367c75))
* **scripts:** bound each tap smoke bench step with a timeout ([7fbc8d8](https://github.com/shortcuts/locationjoystick/commit/7fbc8d8a83a67572777bebf052fe517839059522))
* **scripts:** export_device_golden takes required --captured-on instead of file mtime ([809d372](https://github.com/shortcuts/locationjoystick/commit/809d3725f5c4697782b03c43f6ca90917b502f64))
* **scripts:** harden reconnect matrix harness ([dbc82fe](https://github.com/shortcuts/locationjoystick/commit/dbc82fe6f6949b742731f3608937bc7df1191227))
* **scripts:** screenshot step 25 resets disclosure choice and clears Save bar ([d217a55](https://github.com/shortcuts/locationjoystick/commit/d217a55fe69fef951d5799a3105490534510c8ea))
* **scripts:** screenshot-gallery waits for slow idle launch and bound accessibility service ([2f6dd53](https://github.com/shortcuts/locationjoystick/commit/2f6dd53f697df1d897884aa1a10e670ab32a51b6))
* **service:** check location permission before starting the foreground service ([3ea81a5](https://github.com/shortcuts/locationjoystick/commit/3ea81a50262ffdc72badfe0ba513015bad3bf8ae))
* **settings:** cap QR and code import body at MAX_IMPORT_SIZE_BYTES ([60fbefe](https://github.com/shortcuts/locationjoystick/commit/60fbefe741bf4d59d7e26a6a2fcd3a7157245135))
* **settings:** drop stale reconnect interval, name Reconnect on Menus card, speed warning in selected unit, one Capture name ([0d734d0](https://github.com/shortcuts/locationjoystick/commit/0d734d02e80b0efdf31882ecb1838caf5c7ba07b))
* **settings:** keep mock location check bypass on Settings save ([4e3a811](https://github.com/shortcuts/locationjoystick/commit/4e3a811595af600f5778b928d6834d93c7c9b1f9))
* **settings:** keep open section and scroll across rotation ([1b809cb](https://github.com/shortcuts/locationjoystick/commit/1b809cbccdb1e16881b84969db15ed55c1b78ec8))
* **settings:** keep route groups and clamp imported radius ([6026640](https://github.com/shortcuts/locationjoystick/commit/602664096133e6d7a296280919795f842abe4bbf))
* **settings:** load launch app icons off the main thread ([0930c9c](https://github.com/shortcuts/locationjoystick/commit/0930c9c08519c1d1c5f07988b1b6c01ea6b65e38))
* **settings:** move show altitude override button from General to Menus ([231e304](https://github.com/shortcuts/locationjoystick/commit/231e30426823731f99fdd2aa9b8bc15d1224980c))
* **settings:** move show route jump buttons from General to Menus ([ce13954](https://github.com/shortcuts/locationjoystick/commit/ce139549f70601ecd36fa69d70b7ce7afef54c77))
* **settings:** name game setup, language and last known position on hub cards ([2bebf78](https://github.com/shortcuts/locationjoystick/commit/2bebf7833bc6ee963d365b919f9c40fd6ce70bfb))
* **settings:** prompt for consent when an import restores reconnect on ([871ade4](https://github.com/shortcuts/locationjoystick/commit/871ade45d9cc3a31cc516a9b3de2698e9b8a22e9))
* **settings:** reserve bottom padding so Save/Discard FABs don't cover last entries ([d2d7364](https://github.com/shortcuts/locationjoystick/commit/d2d73643d90e5793f5f1d1c25928bea8b3df2f0d))
* **settings:** roaming distance units follow the speed unit ([aee705e](https://github.com/shortcuts/locationjoystick/commit/aee705ed47d957e1f7203f7e65ab707d23747683))
* **settings:** save tap to walk switch and scale at once ([754431b](https://github.com/shortcuts/locationjoystick/commit/754431bf75359da27b2db3dd6bef2a18bb35d990))
* **settings:** say the capture switch appears after setup ([34b5d12](https://github.com/shortcuts/locationjoystick/commit/34b5d12af7ddcd116ffb9998d9d9f00cdd7782fe))
* **settings:** show full accessibility disclosure whenever consent unrecorded ([53efb8f](https://github.com/shortcuts/locationjoystick/commit/53efb8f9b4e996959801a1d69de5f26ec26bfc7a))
* **settings:** show General first in settings hub ([3beea92](https://github.com/shortcuts/locationjoystick/commit/3beea925a2146657d2280ed0965eb0a32c6b0a0a))
* **settings:** show reset elevation override only while overridden ([1dc1c88](https://github.com/shortcuts/locationjoystick/commit/1dc1c880ece0bcefede93a4cd3ded939a4ee31e7))
* **settings:** split Privacy group into Teleport and walking, Hide the app ([e25ed99](https://github.com/shortcuts/locationjoystick/commit/e25ed99d9477512f4fe6c6f6439f7642fc81003a))
* **settings:** stop debounced flush overwriting tap to walk toggle ([fa4c56f](https://github.com/shortcuts/locationjoystick/commit/fa4c56fa7b55b711a2f1a131c019f06b24da53f6))
* **settings:** tap to walk switch stays on when disclosure already accepted ([1d9254f](https://github.com/shortcuts/locationjoystick/commit/1d9254fa140a5f07657c6dc3908042fb130da472))
* **smoke:** skip drawer nodes in settings hub tests and cover Screen helpers ([f37a23f](https://github.com/shortcuts/locationjoystick/commit/f37a23f2c9d5655327b2c3b1dc06de829fbcfbd2))
* **strings:** sentence case in user-visible strings ([a2f44df](https://github.com/shortcuts/locationjoystick/commit/a2f44dffb51cb5d4c4f9fae44bcc784326367e49))
* **sync:** key NSD adverts by code and mark QR export ([6e40934](https://github.com/shortcuts/locationjoystick/commit/6e409345dee74106e1ec47ab3eeee110709f0139))
* **tap-to-walk:** align docs and remove calibration-walk leftovers ([9131136](https://github.com/shortcuts/locationjoystick/commit/9131136228e806276668d9b9202cf781fd74f14e))
* **tap-to-walk:** auto-fit work stops with the service ([2d4dbf5](https://github.com/shortcuts/locationjoystick/commit/2d4dbf50badc46f3831675b13a5492b6e3998b32))
* **tap-to-walk:** crosshair cancels learning instead of opening the overlay ([8375c47](https://github.com/shortcuts/locationjoystick/commit/8375c47df0b939130084b41bfdb5a63b25ffa2a1))
* **tap-to-walk:** dismiss removes overlay window before first attach ([1da65df](https://github.com/shortcuts/locationjoystick/commit/1da65df57d8c834a4a75ac579b5df70e1b02cee5))
* **tap-to-walk:** fall back to feet row prior on ring merge ([6e87af5](https://github.com/shortcuts/locationjoystick/commit/6e87af5d20039473d03319b42cc6f64cdddcbdbb))
* **tap-to-walk:** frames exist only while the feature is on and stay under a cap ([60165e6](https://github.com/shortcuts/locationjoystick/commit/60165e6b8e568605ee19478a9d7ab57b5ce67d6c))
* **tap-to-walk:** full re-fit needs non-parallel legs, rejects mirrored fits, drops legs after a failure ([c1a7615](https://github.com/shortcuts/locationjoystick/commit/c1a761518185f4c3933685f8df8c1f3fec94e985))
* **tap-to-walk:** learning yields to a user takeover and cancel always stops its own walk ([c74f58b](https://github.com/shortcuts/locationjoystick/commit/c74f58bef3bc69f939ace0333a27d3f654244ec3))
* **tap-to-walk:** learnMap returns an outcome, drop the held tap if the player moved ([01b399f](https://github.com/shortcuts/locationjoystick/commit/01b399f3db336fa6d9a645ad3a1457a3b90ac838))
* **tap-to-walk:** leg with no usable flow is a mismatch, monitor residuals apply the horizon cut ([300dd36](https://github.com/shortcuts/locationjoystick/commit/300dd3640bf633ec878a4ccc0ecee83549534a21))
* **tap-to-walk:** measure the ground map on Slow Walk, gate the Walk profile ([cbfbc6e](https://github.com/shortcuts/locationjoystick/commit/cbfbc6e845961e9ad2f8b345cd0e58f534abca07))
* **tap-to-walk:** near-feet gate ruler and a gate row in minutes ([7c2e260](https://github.com/shortcuts/locationjoystick/commit/7c2e260a73eb2b6239d907519a675e5e49f88388))
* **tap-to-walk:** organic legs keep cross-track motion instead of projecting onto the chord ([c4a8d20](https://github.com/shortcuts/locationjoystick/commit/c4a8d204b6385196e75039b155a9933480662714))
* **tap-to-walk:** persist the suspect flag so a process kill keeps a rejected fit suspect ([aa69d0e](https://github.com/shortcuts/locationjoystick/commit/aa69d0ebf505c32c0bcd5ec8b1fcfd454537f1eb))
* **tap-to-walk:** rewrite stored map only past a small drift ([7c355f0](https://github.com/shortcuts/locationjoystick/commit/7c355f099504740886ce37135349d2e727a21f77))
* **tap-to-walk:** use the feet prior when 8 legs erase the sprite ([b13b2e1](https://github.com/shortcuts/locationjoystick/commit/b13b2e102411e69d3284cd0f12b00ada85fe4691))
* **theme:** system bar icons follow the in-app theme ([d2b7f9f](https://github.com/shortcuts/locationjoystick/commit/d2b7f9f18fea8d639df81c81c4ec0484659f9785))
* **ui:** keep dialog flags and typed names across recreation ([89bd194](https://github.com/shortcuts/locationjoystick/commit/89bd194dbd4bd75d56c1b7d90bf3d5efa5ab027a))
* **widget:** cancel joystick collectors on unbind ([483cbe0](https://github.com/shortcuts/locationjoystick/commit/483cbe050b57f062ef3a6628e8c28c3863e5e636))
* **widget:** match floating map icon order to screen map ([4ddd1f0](https://github.com/shortcuts/locationjoystick/commit/4ddd1f081eb97a518b36c750c55e9bf2bbfe60ad))
* **widget:** put compose test manifest on unit test classpath ([a46401f](https://github.com/shortcuts/locationjoystick/commit/a46401f229469a0a8d6511de2fb088dd630db2a5))
* **widget:** start floating widget at 40% screen height to avoid expand shift ([d0fb7e8](https://github.com/shortcuts/locationjoystick/commit/d0fb7e87e62e56d8bea678b040a9d5beb4bd281a))
* **widget:** stop sending app to background on widget actions ([e97427b](https://github.com/shortcuts/locationjoystick/commit/e97427beed802c57a3d52bcf2f7f1cf5f2e97c39))
* **widget:** theme color for floating map tap panel title ([3cb3218](https://github.com/shortcuts/locationjoystick/commit/3cb3218e6f6340013e32e0458140aa7660c36cdd))
* **widget:** wait 20 s before giving up on a null confirm read ([ed1df16](https://github.com/shortcuts/locationjoystick/commit/ed1df169a6305226c773d0f0e8360e59b60e0fb6))
* **wiki:** collapse inactive sidebar groups ([143e0da](https://github.com/shortcuts/locationjoystick/commit/143e0dae2d4261c7e86c188a6b8dbdd48d1fb2b9))
* **wiki:** collapse On this page list on phones ([aaaaaf1](https://github.com/shortcuts/locationjoystick/commit/aaaaaf138c13d072e1a7234f836ebe54af6600ca))
* **wiki:** keep phone header sticky and open nav as a panel ([c1a2ede](https://github.com/shortcuts/locationjoystick/commit/c1a2ede181358ab3ca6d398590f3b5b864ad53f7))
* **wiki:** size item headings at body text ([c27e3ac](https://github.com/shortcuts/locationjoystick/commit/c27e3acab2f17feb61ec86eb33c6035ae4db3167))


### Performance Improvements

* **settings:** load launch app icons per visible row ([5e0e6d5](https://github.com/shortcuts/locationjoystick/commit/5e0e6d5e4eaf43810d7cee0b450570249e9fd4c6))
* **tap-to-walk:** read only the crop rectangles from the screenshot ([a002f1c](https://github.com/shortcuts/locationjoystick/commit/a002f1c0de90a25d57b1ffa6713f152a2c83ca97))

## [0.27.0](https://github.com/shortcuts/locationjoystick/compare/v0.26.0...v0.27.0) (2026-10-08)


### Features

* **capture:** open chosen app after a handled map link ([537b90b](https://github.com/shortcuts/locationjoystick/commit/537b90b407b5b73526438226e32216deca8f4e48))
* **favorites:** mark one favorite as Home start point ([ab402a5](https://github.com/shortcuts/locationjoystick/commit/ab402a5a86da714bac9fffe5b90aeaa7aaecf136))
* **favorites:** serve hot locations from wiki JSON, cached in app ([0391dae](https://github.com/shortcuts/locationjoystick/commit/0391daeba437d28cfcc744f5b9035e38e1f581e3))
* **geocoding:** add PhotonProvider as second geocoding provider ([e4f6769](https://github.com/shortcuts/locationjoystick/commit/e4f6769bb5843d289eadb92aa40d0c84841a8842))
* **geocoding:** fall back across providers with 10-minute failure cooldown ([1b75a84](https://github.com/shortcuts/locationjoystick/commit/1b75a84104513b7849a0bfe68930855e420fbb12))
* **routes:** serve hot routes from wiki JSON, cached in app ([d9aedc3](https://github.com/shortcuts/locationjoystick/commit/d9aedc3c5ac7f3bed5dcaa7af0fade7d4d48537b))
* **settings:** toggle geocoding providers in Settings &gt; Menus ([29d529a](https://github.com/shortcuts/locationjoystick/commit/29d529a975155462f2cdf1e21c9cffcf5b9eafe0)), closes [#97](https://github.com/shortcuts/locationjoystick/issues/97)
* **ui:** grey idle icons across widget, map FABs, floating map ([fb4ceba](https://github.com/shortcuts/locationjoystick/commit/fb4ceba4536d8495c1e62d0184f07b597764f8ea))
* **widget:** add animated pause reminders ([518ae9a](https://github.com/shortcuts/locationjoystick/commit/518ae9a5469c5b0a5facd3c40b5df607e243a92b))
* **widget:** state colors for icons, drop paused label ([21d59c2](https://github.com/shortcuts/locationjoystick/commit/21d59c2ae97a8496eaaba4ca3c256950bdb463c9))


### Bug Fixes

* **group-sync:** follower mirrors leader speed ([2268fa7](https://github.com/shortcuts/locationjoystick/commit/2268fa7c4cf691d9d9fa65e31c346148c2a8c3de))
* **i18n:** localize cooldown advisory and badge text ([e6f35df](https://github.com/shortcuts/locationjoystick/commit/e6f35df411f660bc06dd37fdf2fa60add8737492))
* **map:** read the current tile source in map callbacks ([ed8b697](https://github.com/shortcuts/locationjoystick/commit/ed8b697c02e1c522669953367c5fad96795a4419))
* **screenshots:** stable Tap to Walk scroll, debug stats reset, clean captures ([b9d0821](https://github.com/shortcuts/locationjoystick/commit/b9d08211d24992e920abaa6dbe103fc2fb6e54d0))
* smoke tests ([9d2770f](https://github.com/shortcuts/locationjoystick/commit/9d2770f8aa8a685eb29e8f85c627fb53a815f701))
* **wiki:** stop mobile layout overflowing the viewport ([53285b4](https://github.com/shortcuts/locationjoystick/commit/53285b47f660ac6c4c759b65a3b8c2e69b82f661))

## [0.26.0](https://github.com/shortcuts/locationjoystick/compare/v0.25.0...v0.26.0) (2026-09-30)


### Features

* **api:** add JSON CRUD for favorites, routes and speed profiles ([33d525e](https://github.com/shortcuts/locationjoystick/commit/33d525e696c1ff619403a25888f25bf09901557b))
* **api:** add movement and state commands to leader control API ([a4bfd7c](https://github.com/shortcuts/locationjoystick/commit/a4bfd7c2cd4f408f99f76faf2ca3d133ca36a16b))
* **drawer:** add Acknowledgements link to wiki page ([d7be9f1](https://github.com/shortcuts/locationjoystick/commit/d7be9f15dd34887872e2b5216396388ea1065ee5))
* **group:** leader Control API toggle with host, port, key on Group Sync screen ([9e5f16b](https://github.com/shortcuts/locationjoystick/commit/9e5f16b2eebee5f4bbdf8102bddee695a2897f82))
* **onboarding:** move compass disclosure from launch dialog into onboarding card ([ebac1a9](https://github.com/shortcuts/locationjoystick/commit/ebac1a93491754d14117093c36d93bc8e7db3564))
* **sync:** serve Bearer-auth /api/v1 routes on leader server ([55cd0d7](https://github.com/shortcuts/locationjoystick/commit/55cd0d732973a6dcd681c8586cf4e13c2173c2ce))
* **wiki:** sidebar outline of current page headings with scroll-spy ([92feff2](https://github.com/shortcuts/locationjoystick/commit/92feff2d39dde8b2d9e1a1192f4e7ff8feb85777))


### Bug Fixes

* **a11y:** stop drawer external links from duplicating on TalkBack ([02706c0](https://github.com/shortcuts/locationjoystick/commit/02706c0287322a5a967fa2e6252eea835b6a6410))
* **compass:** retry heading capture up to 3 times ([9479cd0](https://github.com/shortcuts/locationjoystick/commit/9479cd0e4edf710f8ecaba695b2e2c2ae826cd9a))
* **designsystem:** add light theme warning colors for permission cards ([49827e3](https://github.com/shortcuts/locationjoystick/commit/49827e37f1070d13ccfb5b72f446805400bcf5f2))
* **designsystem:** darken light accent and add light error color for WCAG contrast ([62b5d69](https://github.com/shortcuts/locationjoystick/commit/62b5d692c707a9a9bea9e3428fd9a47eff0aa34e))
* **designsystem:** raise light outline variant contrast to WCAG 3:1 ([20a15e3](https://github.com/shortcuts/locationjoystick/commit/20a15e3596c906481b9ae94b496b4dc68d43b285))
* **designsystem:** raise top-bar toggle contrast to WCAG AA in light theme ([3cd4ef5](https://github.com/shortcuts/locationjoystick/commit/3cd4ef5eab73e5cb103f6e711cd72a13c17698ce))
* **onboarding:** show accessibility disclosure automatically ([27d1d71](https://github.com/shortcuts/locationjoystick/commit/27d1d71cc269f98ec4a4da82a6020d47560825b4))
* pause automatic movement on joystick takeover and clarify widget states ([#107](https://github.com/shortcuts/locationjoystick/issues/107)) ([b028f31](https://github.com/shortcuts/locationjoystick/commit/b028f31e4b713e7535fb57c8f1b4953bdb1a61c4))
* **screenshots:** back out to IdleScreen for overlay shots ([cffc9be](https://github.com/shortcuts/locationjoystick/commit/cffc9beffc0362d8ada2dc1ed714370d77e756bf))
* **screenshots:** expand widget panel taps Expand directly, no false Collapse warning ([dd4b0e6](https://github.com/shortcuts/locationjoystick/commit/dd4b0e6beacd7e014402fd87035d648ae1cd2685))
* **screenshots:** peek for Agree before tapping in step 20 ([b831c4a](https://github.com/shortcuts/locationjoystick/commit/b831c4a4535857c15d0c7c6ea3e3ff752e97510e))
* **screenshots:** press HOME before overlay shots ([a3b40cb](https://github.com/shortcuts/locationjoystick/commit/a3b40cb041e1d4a804949af242adec327aadf08d))
* **screenshots:** reach IdleScreen when a session restores on launch ([dbe078e](https://github.com/shortcuts/locationjoystick/commit/dbe078ebe9691921efaa59f48a554ce8e2d09a61))
* **screenshots:** switch debug stats off after step 18 ([eef3b79](https://github.com/shortcuts/locationjoystick/commit/eef3b79135f9e7c07c4619732d03f2f80c5a6ae3))
* **screenshots:** tap widget overlay buttons by name ([48a4e7f](https://github.com/shortcuts/locationjoystick/commit/48a4e7fbb4d884eaa71ecc7b5bd3b81a3b9e671d))
* **test:** import assertCountEquals in IdleSmokeTest ([daaddbb](https://github.com/shortcuts/locationjoystick/commit/daaddbb2ffaf3a839b1bae24ac669e7e75ee88fb))
* **widget:** make tap-to-walk cancel button accessible ([506c9e2](https://github.com/shortcuts/locationjoystick/commit/506c9e222a1992899a7946439d1a1a939f93dac8))
* **widget:** move debug stats readout into a side popup ([#106](https://github.com/shortcuts/locationjoystick/issues/106)) ([19cf555](https://github.com/shortcuts/locationjoystick/commit/19cf555fc4de01ecdd5bb2309ca78a020b6a8f92))
* **wiki:** render sidebar outline as a tree and pin hash target as active ([00b1239](https://github.com/shortcuts/locationjoystick/commit/00b1239f6d666f4f3dcf9063a9dfec852168a7bc))

## [0.25.0](https://github.com/shortcuts/locationjoystick/compare/v0.24.0...v0.25.0) (2026-09-28)


### Features

* moving the joystick takes over from automated movement ([#96](https://github.com/shortcuts/locationjoystick/issues/96)) ([e9bf703](https://github.com/shortcuts/locationjoystick/commit/e9bf7033d96f97889732d34c13a1b8adb98f3868))
* **settings:** add Capture config section to Settings &gt; Menus ([ff0df4f](https://github.com/shortcuts/locationjoystick/commit/ff0df4f67aca9ce5f43b624377a55673886a93f1))


### Bug Fixes

* **deep-link:** route capture-off VIEW links through confirm sheet ([748d99f](https://github.com/shortcuts/locationjoystick/commit/748d99fa7535285bf2933ac849106abc71ce9383))
* gate the compass Accessibility service to API 30+ and name Accessibility in every locale ([f1f350f](https://github.com/shortcuts/locationjoystick/commit/f1f350f314767cb25d35187e4c73c9dbc5b4366e))
* **screenshot-gallery:** match renamed Tap to Walk dialog buttons ([2380636](https://github.com/shortcuts/locationjoystick/commit/23806361a7c46f84a02d3f6374d6b2d742aff545))
* show the Accessibility disclosure in the normal onboarding flow ([66150ec](https://github.com/shortcuts/locationjoystick/commit/66150ec39835db1f3326b7cd066900790df62a44))
* **smoke-test:** stop map-feature toggle test from mis-clicking Save FAB ([78957f0](https://github.com/shortcuts/locationjoystick/commit/78957f0c287c5126659340a00397e2b9a84ed136))
* stop a cancelled walk from resuming after a teleport ([#99](https://github.com/shortcuts/locationjoystick/issues/99)) ([794ccf7](https://github.com/shortcuts/locationjoystick/commit/794ccf7f74332b36ff9d233bbbaadfc4a442ad03))
* **whats-new:** add missing 0.25.0 changelog entries ([0777548](https://github.com/shortcuts/locationjoystick/commit/077754849577a12708423379759ad2a333a0eab9))

## [0.24.0](https://github.com/shortcuts/locationjoystick/compare/v0.23.0...v0.24.0) (2026-09-23)


### Features

* add disclosure screen for play store publishing ([a9bd704](https://github.com/shortcuts/locationjoystick/commit/a9bd7046a2e6f96b953810aabbc1834acf34869f))


### Bug Fixes

* compress disclosure dialog ([f71a6fb](https://github.com/shortcuts/locationjoystick/commit/f71a6fb40b8752099e79a3eb8cbbcd8de77324f5))
* tap to walk disclosure content ([aeda9be](https://github.com/shortcuts/locationjoystick/commit/aeda9be588b256d04c6187caebba477ba54f6a76))
* **tap-to-walk:** tighten accessibility disclosure and link the guide ([bcf06a5](https://github.com/shortcuts/locationjoystick/commit/bcf06a5126150515f7549b481a65f5d73def451c))
* unit tests ([b24fc73](https://github.com/shortcuts/locationjoystick/commit/b24fc736dc0072230a92434b8ad9599d7d40222b))
* wiki reference screenshots ([d51041c](https://github.com/shortcuts/locationjoystick/commit/d51041ce865e856d4bddbc98e7b1efe91989e252))

## [0.23.0](https://github.com/shortcuts/locationjoystick/compare/v0.22.0...v0.23.0) (2026-09-22)


### Features

* add coordinate capture, paste, and widget workflows ([#78](https://github.com/shortcuts/locationjoystick/issues/78)) ([6032ec5](https://github.com/shortcuts/locationjoystick/commit/6032ec5cbb63422217f4b0c83e694dad4eb4d621))
* **app:** add daily new-version-available badge on home screen ([5a38b6b](https://github.com/shortcuts/locationjoystick/commit/5a38b6b1a37a20435c6f5427705d4d2c221fa0c0))
* **capture:** gate Capture screen behind default-browser setup ([288971d](https://github.com/shortcuts/locationjoystick/commit/288971df8f33d05288588d837524be2cd28ef0d8))
* **capture:** top-bar overflow menu with confirmed Restore default browser ([72177e3](https://github.com/shortcuts/locationjoystick/commit/72177e385ef8d8dca744eca5d01d5002b0f665ab))
* **designsystem:** flat cards, explicit surface tokens, rounder shapes, tighter type, floating map chrome ([3aa4e6b](https://github.com/shortcuts/locationjoystick/commit/3aa4e6bd963a09dc5d40cebabb2edd7408133853))
* **group-sync:** follow leader on by default when joining a group ([60ff6c5](https://github.com/shortcuts/locationjoystick/commit/60ff6c5e3fab175eb2d3ed6a2edbc3fba9d8d599))
* **group-sync:** followers snap to leader teleports, toggle default on ([95532d3](https://github.com/shortcuts/locationjoystick/commit/95532d30f5edf914e17849cdabb2b346dbb6cb42))
* **i18n:** add Traditional Chinese localization ([cd05073](https://github.com/shortcuts/locationjoystick/commit/cd05073565486b4d639b93ac317d897ec9c8bfa2))
* **map:** add MapTileSource model, GCJ-02 projection and settings plumbing ([c480e22](https://github.com/shortcuts/locationjoystick/commit/c480e226373200308565f926c88daf16b24b6391))
* **map:** fallback to real device location on initial launch ([5b7c919](https://github.com/shortcuts/locationjoystick/commit/5b7c9190da528b9b86fa0d4a5ff7688656b8fe1a))
* **map:** fallback to real device location on initial launch ([#84](https://github.com/shortcuts/locationjoystick/issues/84)) ([d197850](https://github.com/shortcuts/locationjoystick/commit/d1978505b6efced9b3fc265256189830336b36ce))
* **map:** raise MapLibre ambient tile cache to 200 MB ([5837c15](https://github.com/shortcuts/locationjoystick/commit/5837c15e3c1bb07973387097b3a0a2fcd55b644b))
* **map:** switch raster tile source per settings and project GCJ-02 at the map boundary ([d758ea6](https://github.com/shortcuts/locationjoystick/commit/d758ea60560a3665e1db1f0670b6acf5a058e03a))
* **nav:** open on Map while spoofing, Home otherwise ([ee4c09e](https://github.com/shortcuts/locationjoystick/commit/ee4c09eeb2be9771957d6fe39f6f50e4f308c065)), closes [#82](https://github.com/shortcuts/locationjoystick/issues/82)
* **net:** cache and back off public-service requests ([3eb816d](https://github.com/shortcuts/locationjoystick/commit/3eb816d4350b404e0f50bf2b832a913929d136fc))
* **roaming:** lower default walk-around radius to 500 m ([dbee2cd](https://github.com/shortcuts/locationjoystick/commit/dbee2cd98bfc9adb9e5ec7fd435a2e8a125bd512))
* **roaming:** replace planting checkbox with mode toggle button in sheet title row ([ef872d8](https://github.com/shortcuts/locationjoystick/commit/ef872d8ef749e8ff0662f6fd0b1b1f81ad761544))
* **settings:** pick the map source from a dropdown ([2b886e1](https://github.com/shortcuts/locationjoystick/commit/2b886e14196cf185668df97849bbfb60b1da6d92))
* **widget:** paste-coordinates off by default on widget and map ([49a5a8f](https://github.com/shortcuts/locationjoystick/commit/49a5a8fbcaed12b92d7e61ddba4c78b3c9075549))
* **widget:** remove Group Sync button from floating widget ([4fe26b7](https://github.com/shortcuts/locationjoystick/commit/4fe26b7b6d2fb1f14cd6a5bd8032b501cbc1db1e))


### Bug Fixes

* **build:** clear compiler deprecation warnings ([351edfc](https://github.com/shortcuts/locationjoystick/commit/351edfc8b7e2839e513f14dfe05234a7de6d11dd))
* **build:** pin Kotlin jvmTarget to 17 in JVM library plugin ([9bfe614](https://github.com/shortcuts/locationjoystick/commit/9bfe614e5677c746dc4232884e808fd1db864550))
* debounce center on map icon ([a3b7ca3](https://github.com/shortcuts/locationjoystick/commit/a3b7ca348c10b61297ac8c6abc09b12e370bf707))
* **group-sync:** keep leader sync server on Stop, pause followers cleanly ([a0dc9c5](https://github.com/shortcuts/locationjoystick/commit/a0dc9c5b3c64510416c04669ad4b53d61582c519))
* **i18n:** clarify Chinese browser fallback labels ([43922f0](https://github.com/shortcuts/locationjoystick/commit/43922f0abb1d84765b470a1960091612ac3579f6))
* **i18n:** complete zh-TW strings to match en/zh-CN key set ([19199f6](https://github.com/shortcuts/locationjoystick/commit/19199f6108703975e8bfedcd9138e1efea388b1b))
* **i18n:** externalize hardcoded strings added on this branch ([5066968](https://github.com/shortcuts/locationjoystick/commit/5066968da65a2e73ba6422f98f7be068fa501505))
* **i18n:** restore value substitution in debug stats strings ([3241731](https://github.com/shortcuts/locationjoystick/commit/32417318b314f64150d6f775f8475d6ac75ae2b4))
* **location:** check fine-location permission and log getLastKnownLocation failures ([21a2b3e](https://github.com/shortcuts/locationjoystick/commit/21a2b3e4b5cd0daad42cccb6d22906a94cf0af58))
* **location:** fall back to app default when no real fix exists ([d56e0af](https://github.com/shortcuts/locationjoystick/commit/d56e0afad3560091428a5e1acbe30001e030a4f2))
* **location:** make restoreLastLocationIfNeeded single-flight ([8be5d0e](https://github.com/shortcuts/locationjoystick/commit/8be5d0ec82a57fa31bf7419aaba87ed9e54ffd4c))
* **map:** fall back recenter to last-known pin without spoofing ([dc5dc5f](https://github.com/shortcuts/locationjoystick/commit/dc5dc5f2dbc394104e895130e207c97238a43a42))
* **map:** keep OSM camera zoom range at MapLibre default ([e0eaae1](https://github.com/shortcuts/locationjoystick/commit/e0eaae1d8277d09cbba2ad1607fbea8be6b393f6))
* **map:** keep the camera inside each tile provider's coverage ([5eb727b](https://github.com/shortcuts/locationjoystick/commit/5eb727bb88afdfa82eb83b8abcb28aedb8190fa3))
* **map:** let roaming sheet size to content like routes/favorites ([a9ed60d](https://github.com/shortcuts/locationjoystick/commit/a9ed60de2d4d824c78e717874b48b7f21ed72232))
* **map:** scope OSM User-Agent/Referer interceptor to OSM tile host ([076673e](https://github.com/shortcuts/locationjoystick/commit/076673e4b6c207f73e6b49fac0f117c01624fd22))
* **map:** stop MapView with the activity to avoid render SIGSEGV on resume ([ab04401](https://github.com/shortcuts/locationjoystick/commit/ab04401a812bb5073b0ceaa77962e544e7d9ab3b))
* **routes:** honor selected map source in paste coordinates screen ([a75c258](https://github.com/shortcuts/locationjoystick/commit/a75c258a53ae4ededa2b9912f08f208b01d70ddc))
* **settings:** drop null default from optString(mapTileSource) ([6e96d12](https://github.com/shortcuts/locationjoystick/commit/6e96d12f6138d5335eb55087aa7ad1e4972c5723))
* smoke tests ([470d73c](https://github.com/shortcuts/locationjoystick/commit/470d73ccf85044963e75fc21658bb33a583479b7))
* **test:** clear androidTest deprecation warnings ([3eee5a6](https://github.com/shortcuts/locationjoystick/commit/3eee5a6f53a5ba63e8babb2fc29acef89f85b733))
* **test:** remove start/pause race in RouteReplayEngineJumpTest ([39cb507](https://github.com/shortcuts/locationjoystick/commit/39cb5076d1700dd9c9ca4d2f335bc9618bccd08a))
* **widget:** light route icon only for route replay and walk-to, not roaming ([57398c4](https://github.com/shortcuts/locationjoystick/commit/57398c4e2291299d466bfa3865bd3e2ec8e3d7c6))


### Performance Improvements

* **location:** show default at once, apply fresh real fix in background ([ea24ab2](https://github.com/shortcuts/locationjoystick/commit/ea24ab2d95fbfa44311557df4ed8ffb04c60c25a))
* **map:** recenter to last-known real fix before waiting for fresh GPS ([c388425](https://github.com/shortcuts/locationjoystick/commit/c38842563de5c1b621e093d4584e850e71aeec24))

## [0.22.0](https://github.com/shortcuts/locationjoystick/compare/v0.21.0...v0.22.0) (2026-09-15)


### Features

* **i18n:** add language picker to onboarding and Settings ([3ed6314](https://github.com/shortcuts/locationjoystick/commit/3ed63148846b9e0e493a541670e7c43e26f94a83))
* **i18n:** add Simplified Chinese translation ([b6d71cd](https://github.com/shortcuts/locationjoystick/commit/b6d71cde8c171efe8407fc90d3d0fc46fef5036f))
* **i18n:** replace language picker row with top-right EN/CN dropdown ([b8a3364](https://github.com/shortcuts/locationjoystick/commit/b8a33640afc4ae82e0cdf2d27dd725db5f5194ad))
* **lint:** extend HardcodedComposeStringDetector to branch/semantics/generic cases ([c1bed5c](https://github.com/shortcuts/locationjoystick/commit/c1bed5cd707c246a663ab677cacc59cb64c754ad))


### Bug Fixes

* **build:** disable AAB language splits so in-app language choice works on Play builds ([a7bbdf3](https://github.com/shortcuts/locationjoystick/commit/a7bbdf35e746200e16619a9c2ca3783a5469d9a2))
* **i18n:** apply chosen locale to overlays and notification on API 28-32 ([4a7edd1](https://github.com/shortcuts/locationjoystick/commit/4a7edd1ea7e4f3ca4a08491e992683ca86aa977c))
* **i18n:** dedupe string keys added in PR [#77](https://github.com/shortcuts/locationjoystick/issues/77) ([8caf803](https://github.com/shortcuts/locationjoystick/commit/8caf8034d2394c617df603d76518a8ba9cc492f3))
* **i18n:** externalize leftover elvis-fallback strings ([ae2bc4b](https://github.com/shortcuts/locationjoystick/commit/ae2bc4b34c8b28cd7502368af1f2a833acd67bac))
* **i18n:** externalize user-facing strings the compose detector misses ([c17d42d](https://github.com/shortcuts/locationjoystick/commit/c17d42d349e5999ce41c1f98d464234b459348b8))
* **i18n:** extract remaining hardcoded strings to strings.xml ([359df1a](https://github.com/shortcuts/locationjoystick/commit/359df1a76dd0884ebcde306f60e730f08fb87c8d))
* **i18n:** generate localeConfig so Android 13+ lists app languages ([43d22d6](https://github.com/shortcuts/locationjoystick/commit/43d22d6d0143d9e16772a1a2367c5e382700620e))
* **i18n:** localize speed profile names from one shared helper ([959b284](https://github.com/shortcuts/locationjoystick/commit/959b28443522a5403dbe95f644f064ad950b6350))
* **i18n:** use per-type full-sentence strings in LjDeleteConfirmDialog ([95e1717](https://github.com/shortcuts/locationjoystick/commit/95e1717398c1ef6ad1dd32c919064bda9b865caf))
* onboarding screenshot ([070fade](https://github.com/shortcuts/locationjoystick/commit/070fade368e73bf827c62b30bee386c1fa223754))
* onboarding strings ([b1cf621](https://github.com/shortcuts/locationjoystick/commit/b1cf6214a0e98cdf4b8189dabad10c4d9047266c))
* **screenshot-gallery:** non-local loop var clobbered seeded route/favorite data ([5e5cf2a](https://github.com/shortcuts/locationjoystick/commit/5e5cf2abdf08b16c5e9612146368a21df3236940))

## [0.21.0](https://github.com/shortcuts/locationjoystick/compare/v0.20.1...v0.21.0) (2026-09-14)


### Features

* **i18n:** externalize hardcoded Compose UI strings to strings.xml ([170269e](https://github.com/shortcuts/locationjoystick/commit/170269ea51d38dbc876d211d71bee63650c77d14)), closes [#73](https://github.com/shortcuts/locationjoystick/issues/73)
* **onboarding:** note no account or login is required ([476683b](https://github.com/shortcuts/locationjoystick/commit/476683bef7e69576b65295e75dcf7978f2c45bb3))
* **routes:** add teleport route type with wait-and-jump waypoints ([6e58e1c](https://github.com/shortcuts/locationjoystick/commit/6e58e1c4d40f1e3482bc653ee9572e7b5e085794)), closes [#72](https://github.com/shortcuts/locationjoystick/issues/72)
* **routes:** bulk wait-time edit and randomized order for teleport routes ([696afd9](https://github.com/shortcuts/locationjoystick/commit/696afd9a0fca86555840f035ebe6a815aef871d5))
* **routes:** dropdown speed picker + teleport waypoint wait editing ([bc228cb](https://github.com/shortcuts/locationjoystick/commit/bc228cb16d8e6840589a752f972716b87f0d48d4))


### Bug Fixes

* **designsystem:** apply safe-drawing insets by default in LjScaffold ([73b901e](https://github.com/shortcuts/locationjoystick/commit/73b901efc6a2f813624b35dc51ecb3c61a5127cf))
* **onboarding:** don't require overlay permission for returning users ([3d1a44a](https://github.com/shortcuts/locationjoystick/commit/3d1a44ac57e238c3521a5e4b834d2a7553ec20ea))
* **roaming:** propagate roaming speed to MockLocationService ([0082143](https://github.com/shortcuts/locationjoystick/commit/00821431c54417b3a7fabc9e13921c3b1b5f1b67)), closes [#74](https://github.com/shortcuts/locationjoystick/issues/74)
* **routes:** force full expansion for start-route bottom sheets ([cfc79fe](https://github.com/shortcuts/locationjoystick/commit/cfc79fe0f4dc95dabc042bc0c9018784d3fde1c7))
* **routes:** stop search result tap from auto-adding waypoint ([bca7e31](https://github.com/shortcuts/locationjoystick/commit/bca7e3146d80086e794d16ae73307b1bfcbbeddf))
* **routing:** consume full tick budget across dense waypoints ([bce39d3](https://github.com/shortcuts/locationjoystick/commit/bce39d3f7e6398f8ce65e713f7754c09366e48f2)), closes [#75](https://github.com/shortcuts/locationjoystick/issues/75)
* **settings:** fix string-blob offset desync and dedupe leaf-column reads ([c17038b](https://github.com/shortcuts/locationjoystick/commit/c17038be1da03064d3a82afc9f5ba1d19a643a24))
* **settings:** parse Realm database structurally for favorites and routes migration ([2e94243](https://github.com/shortcuts/locationjoystick/commit/2e94243eae8cc50a61a567faec038cde58eb5b7c))
* **tap-to-walk:** show accessibility disclosure before opening accessibility settings ([30bdae9](https://github.com/shortcuts/locationjoystick/commit/30bdae9e310a342e5073ad5464a4ab49d68155a3))
* **whats-new:** backfill missing changelog JSONs, guard release CI ([cc136cc](https://github.com/shortcuts/locationjoystick/commit/cc136cce5a119d4bd5847b1698b540c55efda6e3))
* **wiki:** correct changelog domain to locationjoystick.shrtcts.fr ([e5cdd9a](https://github.com/shortcuts/locationjoystick/commit/e5cdd9a61c52d0ed049e3430b51a202ba31f16c4))

## [0.20.1](https://github.com/shortcuts/locationjoystick/compare/v0.20.0...v0.20.1) (2026-09-10)


### Bug Fixes

* **routes:** let speed profile changes override a pinned route mid-replay ([ad081f6](https://github.com/shortcuts/locationjoystick/commit/ad081f61bdd298c5c15bd6425792ed923dfbbf51)), closes [#68](https://github.com/shortcuts/locationjoystick/issues/68)

## [0.20.0](https://github.com/shortcuts/locationjoystick/compare/v0.19.0...v0.20.0) (2026-09-09)


### Features

* **joystick:** animate knob snap-back on release ([9128e0a](https://github.com/shortcuts/locationjoystick/commit/9128e0ac0fdefcbc6bd8494cc67e7a9926d3f2e8))
* **map:** show loading state for OSRM road-following fetches ([b10eb0f](https://github.com/shortcuts/locationjoystick/commit/b10eb0ffe448ba6c666a228b68766cc31319f57b))
* **onboarding:** add step counter above permission cards ([75f0ba7](https://github.com/shortcuts/locationjoystick/commit/75f0ba7a60d778124460f3af7305d05691f3bb44))
* **onboarding:** crossfade step card icon on permission grant ([71e0360](https://github.com/shortcuts/locationjoystick/commit/71e03602a9b35090ca44a19a42adbf65e8be8aa2))
* **qr-transfer:** replace QR share bottom sheet with centered dialog ([67dc2d1](https://github.com/shortcuts/locationjoystick/commit/67dc2d1d4ee0421f6f54dd50b3e763e5bdc5c070))
* **qr-transfer:** show loading state during QR export/import setup ([de355e0](https://github.com/shortcuts/locationjoystick/commit/de355e05cde6901cfc1d69dd70882786073ad74c))
* **routes:** crossfade RouteCard play/pause icon swap ([8d36c80](https://github.com/shortcuts/locationjoystick/commit/8d36c8022289494989bdf7ba72e6688f12d5cf5b))
* **routes:** show loading spinner on Follow-roads route start ([73c040d](https://github.com/shortcuts/locationjoystick/commit/73c040d1f721cb5f9ac47a3770ce1ee43039ea9e))
* **settings:** add wide-layout grid to SettingsHubScreen ([fdb19e4](https://github.com/shortcuts/locationjoystick/commit/fdb19e4eeca817b729e27c7ef2577a2f830815c0))
* **settings:** group overflow menu into Export/Import/Danger sections ([b845f64](https://github.com/shortcuts/locationjoystick/commit/b845f64e766029eb9788b6be2529e2f0a7f27591))
* **settings:** make save/discard FAB clearer, confirm unsaved changes on exit/spoof-start ([cca4312](https://github.com/shortcuts/locationjoystick/commit/cca4312cadfd78b645d9c7af7a1db64afc250892))
* **settings:** move floating map quick walk toggle to Privacy ([1f46cb5](https://github.com/shortcuts/locationjoystick/commit/1f46cb5070f5a15e7eb95bd7bed07e8d5c8fa85d))
* **tap-to-walk:** always run compass detection, no toggle ([3f36f86](https://github.com/shortcuts/locationjoystick/commit/3f36f86c2a329d66b37275e17837cfd5db88ad81))
* **tap-to-walk:** auto-switch to selected app for compass test ([96aea05](https://github.com/shortcuts/locationjoystick/commit/96aea05333488cb39b2cad09cc684893b773ff95))
* **tap-to-walk:** drop manual scale calibration overlay ([f122d4f](https://github.com/shortcuts/locationjoystick/commit/f122d4f38e15dd217fbaa5bac98113ff7db5647c))
* **ui:** add CTA button to routes/favorites empty states ([fdd7eaa](https://github.com/shortcuts/locationjoystick/commit/fdd7eaaaf30aa05c31986a73a2765b4fb34d109c))
* **ui:** add FAB action-sheet menu to Routes and Favorites ([d97716e](https://github.com/shortcuts/locationjoystick/commit/d97716e1e1838a457f20d43186a8dd5a09d0b100))
* **ui:** add press-scale feedback to list-item rows ([86be778](https://github.com/shortcuts/locationjoystick/commit/86be778aa01f058aa35d777055b321e04e3a8599))
* **ui:** add skeleton loading placeholders for routes/favorites ([58ab9a3](https://github.com/shortcuts/locationjoystick/commit/58ab9a3550b8a81444bcd7a0087227f00c7e4968))
* **ui:** danger-section styling for card overflow menus ([1c054af](https://github.com/shortcuts/locationjoystick/commit/1c054af9876c2a5d91b1fe387c568fa9fd827e83))
* **widget:** add elevation shadow to floating panels ([36b06fc](https://github.com/shortcuts/locationjoystick/commit/36b06fcaac7f63594297a6c9bd19a326e68f1a92))
* **wiki:** add feature-section screenshots to tap-to-walk/troubleshooting ([1959025](https://github.com/shortcuts/locationjoystick/commit/19590256c55e67d7ab453c8f0c01729ea27394e4))
* **wiki:** add jump-nav links to settings page ([01802f7](https://github.com/shortcuts/locationjoystick/commit/01802f70d8eb17a62c745487a2cc98404d31f7f8))


### Bug Fixes

* app selection ([5aac3f3](https://github.com/shortcuts/locationjoystick/commit/5aac3f3f33dd3d006c55e5113c082aca54789805))
* **app:** meet 48dp touch target on whatsnew dismiss icon ([974c807](https://github.com/shortcuts/locationjoystick/commit/974c8079c76a543567ab047098e4a5f2ba8d6d0f))
* **designsystem:** make checkbox non-interactive in LjCheckboxRow ([c906ad9](https://github.com/shortcuts/locationjoystick/commit/c906ad917d973dfea5e33b3cbf4116e67cc8b673))
* **designsystem:** match LjSegmentedControl minHeight to 48dp ([d45e5c8](https://github.com/shortcuts/locationjoystick/commit/d45e5c8d580419e7ee463e3e51b3ea76837c3872))
* **designsystem:** meet 48dp touch target for search results ([38549d4](https://github.com/shortcuts/locationjoystick/commit/38549d4499264702c5fc4fe461bf925513fe7e2f))
* **designsystem:** meet 48dp touch target on spoof toggle ([cbcb7fa](https://github.com/shortcuts/locationjoystick/commit/cbcb7fa29842384e0fc284a52c1340019b2c95a1))
* **designsystem:** render LjTopBar title text ([5a935ae](https://github.com/shortcuts/locationjoystick/commit/5a935aeea46b0d927f81b64a667e8c8a36e46444))
* **designsystem:** reveal full location label on long-press ([98fd5e9](https://github.com/shortcuts/locationjoystick/commit/98fd5e94bfa313bd92a8d7a96280dfb63063ddce))
* **favorites,map:** disable save button on invalid input ([3d1bf6f](https://github.com/shortcuts/locationjoystick/commit/3d1bf6f8a1a990c910fd6105df8821eec315029e))
* **favorites:** match empty-state copy across surfaces ([868b843](https://github.com/shortcuts/locationjoystick/commit/868b8432c1b7bcc4af801dcf21f67f97d1830a59))
* **favorites:** match Routes' menu-item copy style ([66c6679](https://github.com/shortcuts/locationjoystick/commit/66c6679ac883d7ca0bc5e01bfb8d576914a4c891))
* **group-sync:** capitalize switch descriptions as complete sentences ([099d61d](https://github.com/shortcuts/locationjoystick/commit/099d61dc0681d10f5c5ff7384f96a2c7f8bae4b8))
* **group-sync:** merge QR icon+label into one a11y node ([6eab441](https://github.com/shortcuts/locationjoystick/commit/6eab4412b55386560b23ba467e83c0287d7dbbce))
* **group-sync:** replace em-dash placeholder with 'Unknown' ([64ae649](https://github.com/shortcuts/locationjoystick/commit/64ae649b37eabc84bcbb2599a35b4e556aa19b4f))
* **location:** guard replay ticks against stale mode ([5d9322a](https://github.com/shortcuts/locationjoystick/commit/5d9322a436c1f750b3ccbf1bee083f355c4a2bd8))
* **location:** reset stale walk-to speed on arrival ([1616254](https://github.com/shortcuts/locationjoystick/commit/16162541d0cbd9fc3a9ab8f7ebd47a257b46263d)), closes [#64](https://github.com/shortcuts/locationjoystick/issues/64)
* **map:** clamp hint text to one line with ellipsis ([cc3826a](https://github.com/shortcuts/locationjoystick/commit/cc3826acc40b9300200956eba01de462451341e6))
* **routes,favorites:** name deleted item in delete-confirm dialogs ([b520f6b](https://github.com/shortcuts/locationjoystick/commit/b520f6b90b8d6a4e9a708ebe4b86a74a6232d59f))
* **routes:** stop route detail speed profile row clipping ([a7afa84](https://github.com/shortcuts/locationjoystick/commit/a7afa84986eef1ec1f49cc36407790070513457b))
* screenshot ([9e207be](https://github.com/shortcuts/locationjoystick/commit/9e207be8ee67f1ae63c35fe17963f7ef948a10ac))
* scripts screenshot ([c5c8f49](https://github.com/shortcuts/locationjoystick/commit/c5c8f49305bbe8f1516c3db2b0db1c014c529b6c))
* **settings:** clarify game-app select in Tap to Walk section ([52e269a](https://github.com/shortcuts/locationjoystick/commit/52e269a2af5526eb299e08a9c41c874f0c821fdf))
* **tap-to-walk:** auto-detect compass, drop manual calibration ([a6a6dee](https://github.com/shortcuts/locationjoystick/commit/a6a6dee682e5c44d2c9c8ca7535289906d3c454f))
* **tap-to-walk:** compute compass angle from blob principal axis ([55012b5](https://github.com/shortcuts/locationjoystick/commit/55012b594211d949680b1c4b734edb5e5b02bb27))
* **test:** open route creator via Add route FAB, not overflow menu ([2e25471](https://github.com/shortcuts/locationjoystick/commit/2e254712d377f721d8455a5ace822656936422e1))
* **test:** scope map title query past nav drawer node ([dc119a7](https://github.com/shortcuts/locationjoystick/commit/dc119a7a19298880d69259dd3382bfe11300f2a2))
* **ui:** animate LjSegmentedControl selection color ([94f7b51](https://github.com/shortcuts/locationjoystick/commit/94f7b510a61a443f40e26a21f6fdead15d1b4d10))
* **ui:** clamp content width on wide viewports ([d5ca62e](https://github.com/shortcuts/locationjoystick/commit/d5ca62ed3ea6184bf2a9381760990ad796ef0e96))
* **ui:** color delete confirm text error red ([e34c966](https://github.com/shortcuts/locationjoystick/commit/e34c9664b95cc8647d21acc2abec1d75f9b6a6bc))
* **ui:** color import Replace button error red ([3e6c955](https://github.com/shortcuts/locationjoystick/commit/3e6c9557be77f782e03117e3cb68de138c560407))
* **whats-new:** hide badge during onboarding ([a1b660a](https://github.com/shortcuts/locationjoystick/commit/a1b660aca8380ad4abf650656520333e3c44aef8))
* **whats-new:** show What's New pill only on home screen ([802d7a9](https://github.com/shortcuts/locationjoystick/commit/802d7a91ff83d747eec5d883c8b42f15e31607fe))
* **whats-new:** shrink pill badge ([51f23c0](https://github.com/shortcuts/locationjoystick/commit/51f23c0770ff8667d5f5e4ba9a768bfeced828c5))
* **widget:** meet 48dp min touch target on panel icon buttons ([003c924](https://github.com/shortcuts/locationjoystick/commit/003c92459e62567c19f72814ae8045240ba6aac1))
* **wiki:** add id to privacy.html h1 for copy-link button ([99e3e76](https://github.com/shortcuts/locationjoystick/commit/99e3e76be45ac5088152e131b6cc71e9b398beba))
* **wiki:** add tablet breakpoint for wiki layout ([e5a97b6](https://github.com/shortcuts/locationjoystick/commit/e5a97b6b72b45c2e14eec0ab3dabb282214d491b))
* **wiki:** deduplicate repeated sentence in settings.html ([1ee7020](https://github.com/shortcuts/locationjoystick/commit/1ee7020ba518c566a5984f39f0bd7ee0bc420bb3))
* **wiki:** prevent pre/code overflow on narrow viewports ([8445953](https://github.com/shortcuts/locationjoystick/commit/8445953675f89636a6fbdccd800ef4b7d951a377))
* **wiki:** wrap share.html url param table in table-wrap/option-table ([8df2b53](https://github.com/shortcuts/locationjoystick/commit/8df2b53cbe830ed3fe78cdb49764ad27dff33830))

## [0.19.0](https://github.com/shortcuts/locationjoystick/compare/v0.18.2...v0.19.0) (2026-09-04)


### Features

* add Go Stamp Rally hot locations and routes for Tokyo ([904afa7](https://github.com/shortcuts/locationjoystick/commit/904afa7099736b2492cca45bfdd451d6741dc116))
* **app:** add What's New popup fetched from wiki changelog ([4adae66](https://github.com/shortcuts/locationjoystick/commit/4adae6650154eccc8fa76b98f23763aaf2cf2f2b))
* **map:** add jitter radius overlay to map screen ([f639ac5](https://github.com/shortcuts/locationjoystick/commit/f639ac5a394cccc389c60bf25634a87788f19727))
* **mock-location:** make idle wobble frequency configurable ([f311070](https://github.com/shortcuts/locationjoystick/commit/f3110704074eabf9a22fcac833aa71960cd08475))


### Bug Fixes

* gate bearingAccuracyDegrees on hasBearing (issue [#58](https://github.com/shortcuts/locationjoystick/issues/58)) ([31e1e05](https://github.com/shortcuts/locationjoystick/commit/31e1e05ebaabda67e83f6ccc2bfcb4ccee8d664f))
* **gps-joystick-import:** support GPX exports, not just Realm .db ([6ab635a](https://github.com/shortcuts/locationjoystick/commit/6ab635a97ab8702808b66ecb0899edd2f0a836e4)), closes [#63](https://github.com/shortcuts/locationjoystick/issues/63)
* **mock-location:** redraw jitter heading every tick, not per-target ([74a2b98](https://github.com/shortcuts/locationjoystick/commit/74a2b98b62a0ef2cfffcc1df860a1d206e507758))
* **mock-location:** remove idle wobble 0.01 m/s floor ([8ec6796](https://github.com/shortcuts/locationjoystick/commit/8ec67968262aaa3c6551fee3778de10a3ed98307))
* replace interval-gated jitter with persistent offset walk ([e85105d](https://github.com/shortcuts/locationjoystick/commit/e85105d423f9bfa10983a63652cb33cf1ba45edf))
* **settings-test:** pin test dispatcher on Favorite/RouteRepository in SettingsViewModelSaveTest ([82b1dab](https://github.com/shortcuts/locationjoystick/commit/82b1dabd206967561c5c80adbeb2edf8dd87453f))
* show unset bearing as — in debug stats overlay ([05f12af](https://github.com/shortcuts/locationjoystick/commit/05f12affffb529cd216b83b7c3ffb6933fcf6c06))
* **widget:** label debug stats altitude as ellipsoidal ([6be7b23](https://github.com/shortcuts/locationjoystick/commit/6be7b23cba7b1eea76488bbe45d63eb693d1f6b3))
* **widget:** pass walkStart from MapSharedState to floating map ([8c8447a](https://github.com/shortcuts/locationjoystick/commit/8c8447a1b15b48c93d0c140c58affcd4b6f560ef))

## [0.18.2](https://github.com/shortcuts/locationjoystick/compare/v0.18.1...v0.18.2) (2026-08-31)


### Bug Fixes

* decouple idle speed wobble from active profile, make it sparse ([ea3ad03](https://github.com/shortcuts/locationjoystick/commit/ea3ad030a058432bc72dd6565a80ca5355f2c5d3))
* scale bearing accuracy with movement instead of a static value ([3aad3f3](https://github.com/shortcuts/locationjoystick/commit/3aad3f3a46b3494da1b18f48000a618bf64ecb46))
* suppress bearing until first movement ([eede1db](https://github.com/shortcuts/locationjoystick/commit/eede1db8ac42f8f5a16d916f5e27aa33ca96bc2d))

## [0.18.1](https://github.com/shortcuts/locationjoystick/compare/v0.18.0...v0.18.1) (2026-08-30)


### Bug Fixes

* sample altitude jitter fresh from anchor each tick, not as random walk ([6f90a2b](https://github.com/shortcuts/locationjoystick/commit/6f90a2b2bed8abbb1f5a789f6f91330947aeeaac)), closes [#54](https://github.com/shortcuts/locationjoystick/issues/54)

## [0.18.0](https://github.com/shortcuts/locationjoystick/compare/v0.17.0...v0.18.0) (2026-08-29)


### Features

* **wiki:** add SEO metadata, sitemap, and page headings ([8242c77](https://github.com/shortcuts/locationjoystick/commit/8242c7769ba8417e42182ce5d07a3824f418e574))


### Bug Fixes

* apply real elevation instantly on spoof start and teleport ([53b2e4d](https://github.com/shortcuts/locationjoystick/commit/53b2e4d32679fd634b203f62aa96ec38cef2b7d4)), closes [#51](https://github.com/shortcuts/locationjoystick/issues/51)
* jitter fetched elevation off round DEM integers ([c8dca87](https://github.com/shortcuts/locationjoystick/commit/c8dca87f82cad9d76e50bdb6129a459d4243105b)), closes [#52](https://github.com/shortcuts/locationjoystick/issues/52)
* show 2 decimal places for altitude in debug stats ([8893635](https://github.com/shortcuts/locationjoystick/commit/88936351c3dfdc8a3bd53da75fb2252c528390e8))

## [0.17.0](https://github.com/shortcuts/locationjoystick/compare/v0.16.0...v0.17.0) (2026-08-29)


### Features

* **location:** add real elevation, altitude jitter, and widget altitude override ([#50](https://github.com/shortcuts/locationjoystick/issues/50)) ([c9ac578](https://github.com/shortcuts/locationjoystick/commit/c9ac578979bd7b1bb9e96f29dfe32700c48610dd))
* **routes:** add walk-via-roads-and-start option ([1ef78b1](https://github.com/shortcuts/locationjoystick/commit/1ef78b100ba324eebf1ba2197aa5d409f8235174))
* **settings:** add option to hide notification icon ([ed15b05](https://github.com/shortcuts/locationjoystick/commit/ed15b0528811fc3054162602e40a3a4ad21eb626))
* **settings:** add setting to bypass mock-location AppOpsManager check ([6e95676](https://github.com/shortcuts/locationjoystick/commit/6e95676afa98047d0bda924aa7b8dcb1a2943200)), closes [#49](https://github.com/shortcuts/locationjoystick/issues/49)
* **settings:** merge vary-altitude checkbox and input ([54cc40c](https://github.com/shortcuts/locationjoystick/commit/54cc40c70a51defb4451c6d8e294a1255706b445))
* **widget:** add opt-in live debug stats to widget panel ([e38f3ae](https://github.com/shortcuts/locationjoystick/commit/e38f3aecacacdfb2df9ab0838a2bd85ad6d06fb6))


### Bug Fixes

* **favorites:** accept comma decimal separator in lat/lon inputs ([03c1958](https://github.com/shortcuts/locationjoystick/commit/03c19580e43c2e5ace9eceb17a8e4af789efbcb9))
* **favorites:** force Locale.US for coordinate formatting ([95a296c](https://github.com/shortcuts/locationjoystick/commit/95a296cb85b06857206824af848a67b0f84ce885))
* **joystick:** clear motion vector and mode on unlock/release ([b444214](https://github.com/shortcuts/locationjoystick/commit/b44421482bd2c1fdfd7b9418c5d11be61e05e851))
* **location:** cache hideNotification so onStartCommand won't revert it ([39cbf4e](https://github.com/shortcuts/locationjoystick/commit/39cbf4e4523c80037c831dd58b2507dd543347a3))
* **location:** collapse dual position writes into one entry point ([d76b027](https://github.com/shortcuts/locationjoystick/commit/d76b02722d69c2594ebfb46450c3826d3e50dc72))
* **location:** keep pushing frozen fix during suspended-mocking pause ([f4a93f4](https://github.com/shortcuts/locationjoystick/commit/f4a93f493444a95429e66d106bb4ecf110503ec6))
* **location:** keep pushing frozen position while route replay paused ([2a96c28](https://github.com/shortcuts/locationjoystick/commit/2a96c28a95fa6400a915a1e7e6e567af937cd199))
* **location:** report travel-direction bearing during replay/roaming ([a721338](https://github.com/shortcuts/locationjoystick/commit/a721338aaf3939426c4a494d632d600537c55a40))
* **location:** zero currentSpeedMs when replay or walk-to ends ([f13fe47](https://github.com/shortcuts/locationjoystick/commit/f13fe47dc50f2baf0e550337bbbe30d9549587e5))
* **map:** accept comma decimal separator in roaming sheet inputs ([629039a](https://github.com/shortcuts/locationjoystick/commit/629039a7d848bc3c20ffd674796d78d7a62b35b7))
* **onboarding:** confirm before skipping mock-location check ([9959ddc](https://github.com/shortcuts/locationjoystick/commit/9959ddcf1bd9074a2d8f1fc619da43f6f6acd05b))
* **routes:** per-tap road toggle for ephemeral replay waypoints ([7ba2f08](https://github.com/shortcuts/locationjoystick/commit/7ba2f0895aa96b750a7a59f81c4093610b6951a1))
* screenshots ([cc5bf2f](https://github.com/shortcuts/locationjoystick/commit/cc5bf2f74bbc7d0a467f1d3f89d894791b337626))
* screenshots ([7d0bd07](https://github.com/shortcuts/locationjoystick/commit/7d0bd072245fc2dc99005670b843ab4d3992bbdc))
* **settings:** accept comma as decimal separator in numeric inputs ([43f0977](https://github.com/shortcuts/locationjoystick/commit/43f09773ae95002cfcf9087857b7aed53db2aad3))
* **settings:** keep explicit empty enabledWidgetFeatures on import ([8ba79d2](https://github.com/shortcuts/locationjoystick/commit/8ba79d24eb5a89357c1d47d6bb2f643028e7e556))
* **smoke-test:** wake screen and dismiss keyguard on every relaunch ([298ccfe](https://github.com/shortcuts/locationjoystick/commit/298ccfe2779a7001ad0e21df15e5e981aa90297f))
* **test:** disambiguate Start button from top-bar spoof toggle ([557ab2f](https://github.com/shortcuts/locationjoystick/commit/557ab2f0f10c7b21511c8c2fc12c4bd7f2bc76f0))
* **widget:** make altitude override field focusable ([276e182](https://github.com/shortcuts/locationjoystick/commit/276e182e6d0843a4379355a16c98a0b6ed0afd34))
* **widget:** react live to hide-widget toggle while spoofing ([69e64ea](https://github.com/shortcuts/locationjoystick/commit/69e64eaf7698c7e5aea19d5313678912d6ee825f))

## [0.16.0](https://github.com/shortcuts/locationjoystick/compare/v0.15.0...v0.16.0) (2026-08-17)


### Features

* **group-sync:** show leader distance and cooldown on follower teleport ([15c51ab](https://github.com/shortcuts/locationjoystick/commit/15c51abd83ff27fab1fbabb227a1c728a74e8696))
* lower minSdk to API 28 (Android 9) ([1a85fd0](https://github.com/shortcuts/locationjoystick/commit/1a85fd0c590cf326543f354a34737d79cc1caa26))
* **routes:** jump to next/previous waypoint during replay ([16d2237](https://github.com/shortcuts/locationjoystick/commit/16d2237288c1129d3fd3c889773964950bf0356c))
* **routes:** let a route pin its own speed profile ([02c61f4](https://github.com/shortcuts/locationjoystick/commit/02c61f4c063eb4962acaf98a5dd4a4e4f9fab6a2))
* **settings:** add Hide floating widget toggle ([47fa195](https://github.com/shortcuts/locationjoystick/commit/47fa195546e859e0e505db48ef4922a5ba7918f0))
* **settings:** add toggle for route jump buttons ([3cc8515](https://github.com/shortcuts/locationjoystick/commit/3cc85152029f18fe82d26a0c533bc08dfff9df65))
* **settings:** add toggle to hide all teleport features ([71923ca](https://github.com/shortcuts/locationjoystick/commit/71923caea5e72dedfcb9e8b830d37452d6353400))


### Bug Fixes

* **ci:** stop skipped release-please job from skipping build ([a71a567](https://github.com/shortcuts/locationjoystick/commit/a71a567b3ada05e613f6fc409a0fd7273b1656a7))
* **export-import:** default enabledWidgetFeatures when missing ([9ef6b0a](https://github.com/shortcuts/locationjoystick/commit/9ef6b0a68834c48f075d7b1d3f7c530c402a678f))
* **favorites:** thread category through addFavorite on import ([f195b9b](https://github.com/shortcuts/locationjoystick/commit/f195b9bddccb073fa9f0f35e98cfecd986ec4b3c))
* **joystick:** stop drags from stealing mode mid-replay/roam/walk ([daface4](https://github.com/shortcuts/locationjoystick/commit/daface4454e3c9169fdf02cf347d18c01544e1a2))
* **location:** persist live position, not just on stop ([f9e3165](https://github.com/shortcuts/locationjoystick/commit/f9e316579fc73a5b5aec673226d8dcb3dfc059bb))
* **location:** write follower catch-up position to repository ([eb6ab73](https://github.com/shortcuts/locationjoystick/commit/eb6ab7314ad160603231ca30be32d0bfe554dd6f))
* propagate leader stop/start to group-sync followers ([f13565f](https://github.com/shortcuts/locationjoystick/commit/f13565f99f7a4c69e6f2da23b7f43c666fc2a40a))
* surface message when leader position unknown on teleport tap ([6d93509](https://github.com/shortcuts/locationjoystick/commit/6d9350960ad8d05126156454b55edcba5ea5b73a))
* **test:** implement missing hideWidgetOverlay members in fake PreferencesDataSource ([060bbe9](https://github.com/shortcuts/locationjoystick/commit/060bbe912e25818bf981abc16609cc91dfc6cb65))
* tests ([99cee96](https://github.com/shortcuts/locationjoystick/commit/99cee96b4adcc02492c5d2ebf9ce071442e8447f))
* **widget:** keep floating map route controls reachable after reopen ([910ae77](https://github.com/shortcuts/locationjoystick/commit/910ae77183d9ba278b6555c38d417b5fbec3ae07))

## [0.15.0](https://github.com/shortcuts/locationjoystick/compare/v0.14.0...v0.15.0) (2026-07-28)


### Features

* add FOSSGIS backend + profile-escalation ladder to OSRM client ([a202a06](https://github.com/shortcuts/locationjoystick/commit/a202a065c95f3cd19bccdc3b2f25cf45440072bb))
* add group sync teleport button to floating widget ([dc60a59](https://github.com/shortcuts/locationjoystick/commit/dc60a59199532e1950b2743e3e64607375322665))


### Bug Fixes

* .gitignore ([bfae6b0](https://github.com/shortcuts/locationjoystick/commit/bfae6b06419d53420d4183c5887b32c00c563632))
* add next point corrupting walk/route state in floating map ([1e45baa](https://github.com/shortcuts/locationjoystick/commit/1e45baaddfb646e68dbe578b8c01c9dfcd52f356))
* build ([bae585b](https://github.com/shortcuts/locationjoystick/commit/bae585bb1564b4cfbb1fcadd29713b5b303cd643))
* build warnings ([6967726](https://github.com/shortcuts/locationjoystick/commit/69677265dbccf17ad2899cf2d57c430b641cdb26))
* **group-sync:** auto-rejoin followers after device restart with async retries ([29fe0ba](https://github.com/shortcuts/locationjoystick/commit/29fe0ba763d14259822a404f97efdd6d359a0c64))
* **group-sync:** cancel follower restoration job on explicit mode change ([d9f4c64](https://github.com/shortcuts/locationjoystick/commit/d9f4c649d5b3f75e1f8b7cd9f132468d6eb8fe76))
* **group-sync:** correct follower restoration attempt count from 6 to 5 ([2a3b7dd](https://github.com/shortcuts/locationjoystick/commit/2a3b7dd595766c1e213fb918bf0fb46140e50823))
* **group-sync:** reset idle-jitter timer in follower mode ([6e9fb8c](https://github.com/shortcuts/locationjoystick/commit/6e9fb8c106d90cd359b4e47cde45952b11f1bd20))
* **group-sync:** resume follower/leader mode on app start, not just screen visit ([ad11365](https://github.com/shortcuts/locationjoystick/commit/ad113659989cc40cd2da59d2c01edcdf131c84dd))
* harden group sync/QR discovery on hotspot networks ([974bb63](https://github.com/shortcuts/locationjoystick/commit/974bb6388100f714c6754689a1dde0bf9add246f))
* hold PARTIAL_WAKE_LOCK while spoofing to survive screen lock ([a71b8fc](https://github.com/shortcuts/locationjoystick/commit/a71b8fce43241b6539bc761dbfab24f632577da6))
* make OSRM calls cancellable, close cancellation leak ([c21cdeb](https://github.com/shortcuts/locationjoystick/commit/c21cdeb5592184f82941ffaf26389e15dfb20148))
* **replay-orchestrator:** clear route waypoints in ephemeral replay completion ([bf37648](https://github.com/shortcuts/locationjoystick/commit/bf37648da4964d84b4d0fff371c3a92413bdc1f0))
* reset group state before GroupSyncSmokeTest runs ([01edcb9](https://github.com/shortcuts/locationjoystick/commit/01edcb9c669f6a2a10dee286e5c5cc23e835017f))
* retry OSRM 429s with longer wait, bump retries to 3 ([5dbcbf2](https://github.com/shortcuts/locationjoystick/commit/5dbcbf254c882aa83e0fa6ee31298ff181d8bbdc))
* **roaming:** apply live speed-profile changes to active roaming walk ([75f812b](https://github.com/shortcuts/locationjoystick/commit/75f812b8d0a99485c170bb9fbea3f158c04560b8))
* **route-replay:** apply live speed-profile changes to active replay ([7beccab](https://github.com/shortcuts/locationjoystick/commit/7beccab2d94de0740c5c123b4297a9e15b5c9b32))
* slow walk speed profile ([6e5e2d0](https://github.com/shortcuts/locationjoystick/commit/6e5e2d07b418d5d01d533ac6dd73e3fb6ff21f51))
* smoke tests ([ff629a5](https://github.com/shortcuts/locationjoystick/commit/ff629a559d67fc3ad8fd3e9c9dffd9afb560013e))
* trim trailing slash from OSRM base URL ([59b6d13](https://github.com/shortcuts/locationjoystick/commit/59b6d1381e7524ec59a83cffdcdc711f2976f8ae))
* widget FAB tap swallowed by drag detection on noisy touch input ([b6498cc](https://github.com/shortcuts/locationjoystick/commit/b6498cc17b6645104e1aa76c936feab643d43e89)), closes [#34](https://github.com/shortcuts/locationjoystick/issues/34)

## [0.14.0](https://github.com/shortcuts/locationjoystick/compare/v0.13.0...v0.14.0) (2026-07-16)


### Features

* **designsystem:** add light theme variant ([fb71f81](https://github.com/shortcuts/locationjoystick/commit/fb71f81a344f5b0c39c9545785429d2ef63f3083))
* **favorites:** add search bar and category field for hot locations ([2a7dd9d](https://github.com/shortcuts/locationjoystick/commit/2a7dd9df5796fb34b8dcac515bd6a7075696e777))
* **search:** allow raw coordinate input in search bar ([399ce3e](https://github.com/shortcuts/locationjoystick/commit/399ce3ebb7152f2614a451a427ac6080412f2def))
* **settings:** add Reset all data button ([ca60e97](https://github.com/shortcuts/locationjoystick/commit/ca60e9799dfdb0dfcc17a4d91ebe5dca6418b885))
* **settings:** add Slow Walk and Drive speed profiles ([802f940](https://github.com/shortcuts/locationjoystick/commit/802f940eab295e3c4bee22eeb1f21a41426a7253))


### Bug Fixes

* **click-to-move:** prevent stale replay cancellation from wiping walk polyline ([2a1cb5f](https://github.com/shortcuts/locationjoystick/commit/2a1cb5f869ff0212d9674831da02d920c3514396))
* group sync disconnects ([e14777f](https://github.com/shortcuts/locationjoystick/commit/e14777ff26f4db311a6839a0652e5eb101648be5))
* **group-sync:** check group existence immediately on screen entry ([782788e](https://github.com/shortcuts/locationjoystick/commit/782788e8b4bac39baa6068cb73997c50539a3a48))
* **group-sync:** follower reports leader bearing once caught up ([0c765bc](https://github.com/shortcuts/locationjoystick/commit/0c765bc849d50718048a9c6e5f1d533c9c57b2eb))
* **group-sync:** follower walks toward leader instead of teleporting ([ebbea12](https://github.com/shortcuts/locationjoystick/commit/ebbea12093fcd1eafbdb7e25a5b37d98e7636bc7))
* **group-sync:** keep leader broadcasting position while paused ([be88a2b](https://github.com/shortcuts/locationjoystick/commit/be88a2b4150702f843fb9821654e094a98bb08e3))
* **group-sync:** reassert FOLLOWER mode after bootstrap startSpoofing ([576bfb4](https://github.com/shortcuts/locationjoystick/commit/576bfb47ce1444fdd16a3f101f2a78ca1572c9f9))
* **group-sync:** reset stale speed/bearing when exiting follower mode ([f4d9fb8](https://github.com/shortcuts/locationjoystick/commit/f4d9fb806c55e5a8505126e996996032eaa42173))
* **group-sync:** retry on consecutive failures ([7f4e321](https://github.com/shortcuts/locationjoystick/commit/7f4e321772f7adbc0df4c77274a242353768fea3))
* **group-sync:** stop leader spoof from dying on natural completion ([21a3db0](https://github.com/shortcuts/locationjoystick/commit/21a3db0312649e68a855f9b820e960a2815bcd58))
* **location:** relocate kdoc for advanceSuspendedPhase function ([19070c7](https://github.com/shortcuts/locationjoystick/commit/19070c700f47302345b610e4f071e00df8b5a2d7))
* **settings:** pin GPS Joystick import regression, fix SCHEMA_NAMES collision bug ([ee0fad0](https://github.com/shortcuts/locationjoystick/commit/ee0fad07c601c6206505d0bbd1dc7441830f19e3))
* smoke tests ([edd1810](https://github.com/shortcuts/locationjoystick/commit/edd1810007a3f014d8e0de8be53790602a39c14c))
* **widget:** keep floating map FAB column pinned right when route controls expand ([0075017](https://github.com/shortcuts/locationjoystick/commit/0075017dc50b267cbc3aac15a5d512738aca8047))
* **widget:** remove spoofing start/stop control from floating map ([08b79f4](https://github.com/shortcuts/locationjoystick/commit/08b79f4043f1043204320c4e3003c3f43c7e9b8f))

## [0.13.0](https://github.com/shortcuts/locationjoystick/compare/v0.12.0...v0.13.0) (2026-07-04)


### Features

* **group-sync:** show snackbar when follower disconnects from group ([fc0393c](https://github.com/shortcuts/locationjoystick/commit/fc0393c317863e7ef8f399486e72b71c84dd391b))
* **settings:** tag Tap to Walk section as Beta ([246a57f](https://github.com/shortcuts/locationjoystick/commit/246a57f98277cea43aa69645279342e5e18339e7))
* **ux:** show location name in Start button ([f046b8d](https://github.com/shortcuts/locationjoystick/commit/f046b8d5791b40b2a63ee76f48c759c5d2ad8ebe))
* **widget:** add compass-aware tap-to-walk orientation ([ae94991](https://github.com/shortcuts/locationjoystick/commit/ae94991bac7a5b06288107feb7e31b4ee7a1f1d1))
* **widget:** add Tap to Walk — floating map quick walk + screen overlay ([7c93b7d](https://github.com/shortcuts/locationjoystick/commit/7c93b7d629f5ee737ecb9e678aa4448f11fb8d75))


### Bug Fixes

* **compass:** calibrate default region to match Pokemon Go compass position ([73914c1](https://github.com/shortcuts/locationjoystick/commit/73914c161ce2c0c35fb45c9fb95c235d83ba61c6))
* **group-sync:** restore follower polling after app/device restart ([9022ac9](https://github.com/shortcuts/locationjoystick/commit/9022ac97ae61d7cfe2d39ccced8783de8b5bff12))
* **group-sync:** restore leader after reboot and reconnect follower on network change ([53a44c7](https://github.com/shortcuts/locationjoystick/commit/53a44c7444e61072d95800acb62c7ea985306f8a))
* **group-sync:** stub groupLostEvent in tests + fix line length ([180cc1e](https://github.com/shortcuts/locationjoystick/commit/180cc1e8173019c274f3bab75cb7d0a19b82564c))
* remove elevation controls feature ([9737f9c](https://github.com/shortcuts/locationjoystick/commit/9737f9ce6e0a012e10224f9e648d045eeb86c6ea))
* **routes:** support bare &lt;wpt&gt; GPX imports with no trk/rte wrapper ([7774050](https://github.com/shortcuts/locationjoystick/commit/7774050513d40618063c927be1db7c5974d04dd5)), closes [#27](https://github.com/shortcuts/locationjoystick/issues/27)
* **speed-profiles:** lower minimum speed floor to allow sub-0.1 mph values ([ffb426e](https://github.com/shortcuts/locationjoystick/commit/ffb426eab5b75a574e0d5e6f855f4bbbce3afa67)), closes [#26](https://github.com/shortcuts/locationjoystick/issues/26)
* **tap-to-walk:** calibrate default scale for Pokemon Go ([a44e6ba](https://github.com/shortcuts/locationjoystick/commit/a44e6ba8385281b7acd7fd50196af374c4e8593b))
* **tap-to-walk:** calibrate default scale for Pokémon Go, switch to slider ([8ed0280](https://github.com/shortcuts/locationjoystick/commit/8ed0280055d0737e42c8a8c84d6764e854f39686))
* **tap-to-walk:** update draft test for Int→Double scale migration ([d628b0c](https://github.com/shortcuts/locationjoystick/commit/d628b0cd535dd931d07d94269b5b1fb3473b4eef))
* **ux:** add accent-color border to compass calibration drag area ([b06a467](https://github.com/shortcuts/locationjoystick/commit/b06a46766df8aa5476b4b779531a480f977f8d24))
* **ux:** increase start/stop button background opacity for readability ([d625eac](https://github.com/shortcuts/locationjoystick/commit/d625eacef2c77c456a0315247e69cc2bf2ce1c99))
* **walk:** prevent walk A onArrival from clobbering walk B state ([90f5bc9](https://github.com/shortcuts/locationjoystick/commit/90f5bc9379103e125060e6651e930c44d78ab401))

## [0.12.0](https://github.com/shortcuts/locationjoystick/compare/v0.11.0...v0.12.0) (2026-06-24)


### Features

* **routing:** add OSRM retry, bisection, and reason-specific error reporting ([d2f8910](https://github.com/shortcuts/locationjoystick/commit/d2f8910dbca98523bbafcb8b9b730aba2a4697b8))
* **settings:** unify widget/map feature config with drag-reorder, drop redundant map spoof toggle ([1c87889](https://github.com/shortcuts/locationjoystick/commit/1c87889e663efdeec3bad186cb43a463f5442d8f))
* **ux:** unify state handling across Map and Routes screens ([c0febbf](https://github.com/shortcuts/locationjoystick/commit/c0febbfab56159ac31b50067b9ee3b9b7eb3dad5))


### Bug Fixes

* **designsystem:** center and shrink navbar start/stop toggle ([91730ba](https://github.com/shortcuts/locationjoystick/commit/91730ba79a3b67eb10fec0f589ffa5013dc161e5))
* do not display start/stop button in the navbar ([97a8f80](https://github.com/shortcuts/locationjoystick/commit/97a8f80ea1fe32a60648f79bdba3cf808f3de457))
* **group-sync:** re-resolve leader host:port via NSD when re-enabling follower mode ([5ed10e6](https://github.com/shortcuts/locationjoystick/commit/5ed10e69124557f98353e49597208801df55830b))
* restore correct spoof-toggle accessibility label; expand smoke coverage ([1a93e1b](https://github.com/shortcuts/locationjoystick/commit/1a93e1b7bca898b40330c25eda4e64ba46285f06))
* **routes:** import each GPX trk/rte as a separate route ([ed805db](https://github.com/shortcuts/locationjoystick/commit/ed805db7ed4c6abc344b7cdf0d477cc0c408d88d))
* settings screen ux ([6962a90](https://github.com/shortcuts/locationjoystick/commit/6962a9095369ea1f67b538bfb2c0108b3b3378cd))
* **test:** widen flaky quadrant-distribution tolerance in RoamingEngineTest ([aab627b](https://github.com/shortcuts/locationjoystick/commit/aab627b275028961e5315f352720f6b2145eda0c))
* **ux:** bump FAB touch target from 36dp to 48dp minimum ([931c545](https://github.com/shortcuts/locationjoystick/commit/931c5452c7d2983801be4bc02b5ca1efa7001b3e))
* **ux:** tune FAB touch target to 42dp ([89a8a74](https://github.com/shortcuts/locationjoystick/commit/89a8a741c60a708ce604daa94486193a7af94c36))

## [0.11.0](https://github.com/shortcuts/locationjoystick/compare/v0.10.0...v0.11.0) (2026-06-21)


### Features

* **deep-link:** intercept Google Maps location links ([d66a8b0](https://github.com/shortcuts/locationjoystick/commit/d66a8b08c8dff2ad521730c7504f79ec4063fd56))
* **qr:** allow typing a code as an alternative to scanning ([dae984c](https://github.com/shortcuts/locationjoystick/commit/dae984c473072142f5c0c3eb1240638920cfdc36))
* **scripts:** add Play Store FOREGROUND_SERVICE_LOCATION demo video script ([e44d6e0](https://github.com/shortcuts/locationjoystick/commit/e44d6e0616679bfe4f391f5211872e6d9a08ce79))
* **ui:** add global start/stop spoofing button to every top bar ([d10d7d1](https://github.com/shortcuts/locationjoystick/commit/d10d7d168e3ccdab49b2aae7a2e84f58bc99d67c))
* **ui:** redesign top bar start/stop control as icon button ([f072aa4](https://github.com/shortcuts/locationjoystick/commit/f072aa4ff1f3bd8be685e2794ba6947021ab13b7))
* **wiki:** add copy-link button to wiki page headings ([f8afe71](https://github.com/shortcuts/locationjoystick/commit/f8afe718d77e031bdb6b5c44af584eb51f1be4d8))


### Bug Fixes

* allow coodinates to be sent ([5197ba6](https://github.com/shortcuts/locationjoystick/commit/5197ba67e03b045eb0191069bd5e019d7b850baf))
* **deep-link:** prefer place data=!3d!4d coords over @ camera segment ([1fd2c7f](https://github.com/shortcuts/locationjoystick/commit/1fd2c7f78b8123dbd29f8536a415ef5e0f908898))
* **deep-link:** resolve shortened Google Maps share links ([05d0e70](https://github.com/shortcuts/locationjoystick/commit/05d0e7076d964a1b2050a2544093e9ee4f2fdb23))
* **deep-link:** show snackbar feedback when link parse/resolve fails ([8aa2b2b](https://github.com/shortcuts/locationjoystick/commit/8aa2b2b757ca09239db6be590f3357d29221cfbd))
* **group-sync:** auto-leave group when leader/group is gone ([fe04a44](https://github.com/shortcuts/locationjoystick/commit/fe04a4484b7aa88260f5bb8dd6d0539f44e4709c))
* **group-sync:** resume leader role and re-resolve follower address on OS restart ([7717f86](https://github.com/shortcuts/locationjoystick/commit/7717f866ef22ab4f3c0aa74fdc523a7d824f657d))
* **qr:** correct camera frame rotation in QR scanner ([889c791](https://github.com/shortcuts/locationjoystick/commit/889c791ac4f4ed54c5065469df45111bd30630f2))
* **qr:** make exported QR codes scannable ([578a788](https://github.com/shortcuts/locationjoystick/commit/578a788f4f0d459e2e2aa69714b2f16b43ccc82d))
* **roaming:** always use OSRM foot profile, retry driving on failure ([2bc7b60](https://github.com/shortcuts/locationjoystick/commit/2bc7b60a21c4863e35be1603c8b755ef9f36110a))
* **roaming:** snap waypoints to nearest road on OSRM NoSegment ([d7fd90b](https://github.com/shortcuts/locationjoystick/commit/d7fd90b92eae6ea326391a089c85f978d97e4a4e))
* **settings:** give each QR-import caller sole ownership of fetching flag ([92ec468](https://github.com/shortcuts/locationjoystick/commit/92ec4687716463658fe71e80885f778e1edf0e0a))
* **settings:** make fetchAndImportExport sole owner of qrImportFetching ([3ab7828](https://github.com/shortcuts/locationjoystick/commit/3ab7828f8ba99613f786d6500b598ad68a8ce76e))
* **settings:** remove hard 54 km/h cap on speed profiles ([1f43a5f](https://github.com/shortcuts/locationjoystick/commit/1f43a5fa9051485e245cb5a3d71e2ca3dd92078d)), closes [#20](https://github.com/shortcuts/locationjoystick/issues/20)

## [0.10.0](https://github.com/shortcuts/locationjoystick/compare/v0.9.0...v0.10.0) (2026-06-18)


### Features

* **group:** add 6-char group code and in-app QR scanner for joining ([021fabf](https://github.com/shortcuts/locationjoystick/commit/021fabfb65c87a0a972f3176c02f7a0940a85b81))
* **group:** leader/follower location sync over local network ([fef82be](https://github.com/shortcuts/locationjoystick/commit/fef82bed02fa650c44a5dae0169892d3d5aee83b))
* **group:** show follower count on leader and follower screens ([4a9da0c](https://github.com/shortcuts/locationjoystick/commit/4a9da0c1ea1bd7baaf41d6631c4610ebd8f71d93))


### Bug Fixes

* allow group creation ([4c86a39](https://github.com/shortcuts/locationjoystick/commit/4c86a39f0bdb4a5f7b4b05c0f7007ee3ce49025b))
* **group:** follower preserves per-device jitter uniqueness ([d822d6e](https://github.com/shortcuts/locationjoystick/commit/d822d6ef05f9e924790f2e703902a3ecbea98bf4))
* **group:** follower starts at ocean and leader shows 0 followers ([d55d967](https://github.com/shortcuts/locationjoystick/commit/d55d96739c6f98ad89cb191a3309056809de8618))
* **group:** harden leader/follower sync — security, correctness, test coverage ([e561637](https://github.com/shortcuts/locationjoystick/commit/e561637635a811b05daa3aa735b5ffab808c3301))
* **nav:** reorder drawer items to match idle screen, add external link icon to Website ([9877150](https://github.com/shortcuts/locationjoystick/commit/9877150ea883fb3562508f3697f67fb936ba7659))

## [0.9.0](https://github.com/shortcuts/locationjoystick/compare/v0.8.0...v0.9.0) (2026-06-13)


### Features

* **import:** support rtept GPX format from GPS Joystick ([9c3e754](https://github.com/shortcuts/locationjoystick/commit/9c3e75479a8b7bd7880e54c488f41e553e087cc2))
* **roaming:** pre-plan full route before walking begins ([cd20918](https://github.com/shortcuts/locationjoystick/commit/cd2091821871a9eea08620cbb1f5d4dcd4e5a11f))
* **widget:** show red dot badge on FAB when route/walk completes ([eb671f9](https://github.com/shortcuts/locationjoystick/commit/eb671f98164f59e8172b02d8306f00c1ee22ee15))
* **widget:** show route state in floating map with stop/pause controls ([6bcde30](https://github.com/shortcuts/locationjoystick/commit/6bcde309e6f73c5ecdc3e0bd81b3fd1d30e586aa))


### Bug Fixes

* **map:** center camera on favorite when not spoofing ([de4df41](https://github.com/shortcuts/locationjoystick/commit/de4df4164140107863b1fe66956a332b4fdaeca3))
* **routing:** harden OsrmClient for release builds ([252d4a4](https://github.com/shortcuts/locationjoystick/commit/252d4a4517fe623155c0b28d8678db9134ba7913))
* **version:** set versionName in manifest and fix stale 0.7.1 constant ([336fcde](https://github.com/shortcuts/locationjoystick/commit/336fcdeee451a5c7547a1076b2da1f3b41143b9d))
* **walk:** cancel ephemeral replay when starting a new walk-to ([a4e0a57](https://github.com/shortcuts/locationjoystick/commit/a4e0a57d88fc94ca8c57f071b52ba26e5fc30d38))
* **walk:** cancel in-flight OSRM request when starting new walk-to ([311729f](https://github.com/shortcuts/locationjoystick/commit/311729f23b4b347b7d9f789687e250618de7a4a7))

## [0.8.0](https://github.com/shortcuts/locationjoystick/compare/v0.7.1...v0.8.0) (2026-06-12)


### Features

* display app version on idle, onboarding, and settings screens ([007a5b4](https://github.com/shortcuts/locationjoystick/commit/007a5b4da52f8d70b98377e8fd4565ac558f55b9))
* show cooldown and distance in floating widget favorites ([0d16dea](https://github.com/shortcuts/locationjoystick/commit/0d16dea9a26b00f219a62c68af812541d50321cb))


### Bug Fixes

* allow all file types in GPX import picker ([982a910](https://github.com/shortcuts/locationjoystick/commit/982a910d14c9f25390debffc21b194810072fc48))
* make upsertHotRoutes atomic via @Transaction batch method ([0cb3980](https://github.com/shortcuts/locationjoystick/commit/0cb39800aaddd2ae924b7f906ff0fca09ed6e709))
* serialize missing fields in export/import codec ([e687fba](https://github.com/shortcuts/locationjoystick/commit/e687fba205225885ea8aef74e288233db69bf6ac))
* **settings:** swap inverted export/import icons ([fced915](https://github.com/shortcuts/locationjoystick/commit/fced9151af89f7b8046a6ea1fe16bf9d4dd32844)), closes [#15](https://github.com/shortcuts/locationjoystick/issues/15)
* surface OSRM fallback to user when walk via roads silently degrades ([694332b](https://github.com/shortcuts/locationjoystick/commit/694332ba3b0a866c06d27fd003f1345d43bf281c))

## [0.7.1](https://github.com/shortcuts/locationjoystick/compare/v0.7.0...v0.7.1) (2026-06-11)


### Bug Fixes

* trigger release ([d448ba0](https://github.com/shortcuts/locationjoystick/commit/d448ba0d97c8fbeab53c86a4b0fee8a2e8afb3b9))

## [0.7.0](https://github.com/shortcuts/locationjoystick/compare/v0.6.0...v0.7.0) (2026-06-11)


### Features

* add Via Roads variants for all hot routes ([7ed72c2](https://github.com/shortcuts/locationjoystick/commit/7ed72c25555e5e517a4eb0103d9afcc5f6153d07))


### Bug Fixes

* cancel previous replay job before starting a new one ([23c59dc](https://github.com/shortcuts/locationjoystick/commit/23c59dc2935e0621df0559c035f08ceb33489f3a))
* preserve app data on install-on-phone by skipping uninstall ([d002184](https://github.com/shortcuts/locationjoystick/commit/d002184f702703d2c0dff1abf933883504be06c3))

## [0.6.0](https://github.com/shortcuts/locationjoystick/compare/v0.5.0...v0.6.0) (2026-06-11)


### Features

* add CPH hot locations ([7fa0f60](https://github.com/shortcuts/locationjoystick/commit/7fa0f60d567b3746c1e13c3f29c5abdf397e9235))
* add Go Fest Copenhagen 2026 hot locations and hot routes ([3caeb59](https://github.com/shortcuts/locationjoystick/commit/3caeb59905ab449afcf589d58d13fa5934f9719b))
* add quick-action buttons to foreground service notification ([c9aadcf](https://github.com/shortcuts/locationjoystick/commit/c9aadcfe7fca405b94c3ff969af8d9e55d1a4414))
* add reverse name search ([07a7afb](https://github.com/shortcuts/locationjoystick/commit/07a7afbe13e569e24414858723a370558641c05f))
* map menu in settings ([b1c77a4](https://github.com/shortcuts/locationjoystick/commit/b1c77a47b563e27c8e1081dd9e805f418273dfaf))
* **map:** pin persists after sheet dismiss; rename button to Close ([640e681](https://github.com/shortcuts/locationjoystick/commit/640e681cf290f45c67a41625a4a3aa4020982ad9))
* mock step counter to complement GPS spoofing ([1706809](https://github.com/shortcuts/locationjoystick/commit/1706809b492e3b07b4ec7e4243ea9c995984b64e))
* use GitHub issue templates for bug reports and feature requests ([8bdca34](https://github.com/shortcuts/locationjoystick/commit/8bdca34c1245cca14b9bf9f2bf5ea46649294ba5))


### Bug Fixes

* add deleteHotRoutes stub to FakeRouteDao in core:testing ([e1c3673](https://github.com/shortcuts/locationjoystick/commit/e1c3673b729dacc3bc8b752e354717ed206d502e))
* add native debug symbols to release build ([8c760e9](https://github.com/shortcuts/locationjoystick/commit/8c760e9243a5e88dc098b647331d57c8c12c9f6f))
* codebase consistency ([e022453](https://github.com/shortcuts/locationjoystick/commit/e02245337302aafbc85fb474205348f82754de80))
* DocSearch button overflow and wiki-serve port cleanup ([676a49c](https://github.com/shortcuts/locationjoystick/commit/676a49c24aa0b8d04ee3ca712928746f1f561796))
* pass context to RouteRepository in DataModule ([7c7f727](https://github.com/shortcuts/locationjoystick/commit/7c7f727413ef41424c9d4b155d85166823148625))
* preserve road-following for first leg when adding ephemeral waypoint ([d51f64a](https://github.com/shortcuts/locationjoystick/commit/d51f64ac62acb92b771d76e16b8ff27d6b7ceb4d))
* reset all scroll state ([b42729a](https://github.com/shortcuts/locationjoystick/commit/b42729a9d68920ee5196a92171a6fd60d9df94c9))
* screenshots ([28f1f3c](https://github.com/shortcuts/locationjoystick/commit/28f1f3cbb48e74b5daff5e83dfb1668584d198ed))


### Performance Improvements

* reduce GC pressure and eliminate ANR risk in mock location stack ([f8ff233](https://github.com/shortcuts/locationjoystick/commit/f8ff2330f07514184df8155ae242fce205a37e3c))

## [0.5.0](https://github.com/shortcuts/locationjoystick/compare/v0.4.1...v0.5.0) (2026-06-08)


### Features

* add 'walk via roads' option to floating widget map bottom sheet ([3989d83](https://github.com/shortcuts/locationjoystick/commit/3989d830429a7f25642a7f14466cbbf2a63a031e))
* add missing export fields for hot locations and jitter settings ([d3ff603](https://github.com/shortcuts/locationjoystick/commit/d3ff6034c7eb5c493434ee1061e40dd08f5d9c2b))
* add support for geo: URI scheme from coorward.html and similar tools ([3bf7a96](https://github.com/shortcuts/locationjoystick/commit/3bf7a964ba565177094c49c51b93fb02455f518c))
* categorize hot locations by country/city with hierarchical checkboxes ([d65d32f](https://github.com/shortcuts/locationjoystick/commit/d65d32fbd91a58bce758891f61a2f0db0f85f290))
* per-location hot locations selection + 6 Chicago locations ([21a716b](https://github.com/shortcuts/locationjoystick/commit/21a716b438982ffa26594a530a507c6bc15ec915))
* show green dot on map when tapping a walk/waypoint location ([4e2d414](https://github.com/shortcuts/locationjoystick/commit/4e2d41419c4466dfa494395cf74d14b8282adf3b))
* show tap marker on map and allow repositioning while sheet is open ([ad10141](https://github.com/shortcuts/locationjoystick/commit/ad10141c6de9c61bbb654701de4081bcb17462e0))
* **wiki:** add Algolia DocSearch v4 ([972dc37](https://github.com/shortcuts/locationjoystick/commit/972dc37084daa21d6aa91519c2cc56e845371ec4))


### Bug Fixes

* accept application/xml and text/xml MIME types in GPX file picker ([0c32981](https://github.com/shortcuts/locationjoystick/commit/0c32981d9c950bb98cfde1fcd8676cc66248968f)), closes [#10](https://github.com/shortcuts/locationjoystick/issues/10)
* allow infinite "Add next point" chaining in widget floating map ([b46675e](https://github.com/shortcuts/locationjoystick/commit/b46675e71e9558bf199ce1a4b9f510be003e6b40))
* clear map traces when walk/route/ephemeral replay completes ([aa95a65](https://github.com/shortcuts/locationjoystick/commit/aa95a65681937f9eb1f1b8c8b4c93f419053ea03))
* flicker on cooldown display ([3736143](https://github.com/shortcuts/locationjoystick/commit/37361430b922be5994eb0c46433a837577a215f6))
* keep map floating view open after walk/roaming actions ([003d2c4](https://github.com/shortcuts/locationjoystick/commit/003d2c439c9d0abcfa25f3621ce98c46c3ff15fc))
* persist last location regardless of spoof state ([2ed6078](https://github.com/shortcuts/locationjoystick/commit/2ed607842fa02a2e20512d6bd5ec2af342185028))
* persist sort of routes/favorites ([0b10cd6](https://github.com/shortcuts/locationjoystick/commit/0b10cd6ebcb086aa06f64cbcf8d3f7ba43b20605))
* reduce refresh rate on cooldown ([5aaf31a](https://github.com/shortcuts/locationjoystick/commit/5aaf31a9bcac8b8d9d53133b00d63e957fa8b4eb))
* remove redundant city/country names from hot locations ([ef1b587](https://github.com/shortcuts/locationjoystick/commit/ef1b5870de9b12b01f65d7f05d69a261d8408149))
* remove StateFlow.value calls within composition in WidgetPanelPresenter ([9d60c05](https://github.com/shortcuts/locationjoystick/commit/9d60c0561d373f37075abe57df6b670e4b3db8ac))
* reset zoom to default when re-centering camera ([29af51d](https://github.com/shortcuts/locationjoystick/commit/29af51dff133069d6fca6c92b1ada7d1d3c2aeea))
* resolve all Kotlin compiler warnings ([34277bb](https://github.com/shortcuts/locationjoystick/commit/34277bb854d0a837c92497707d2589a96226b281))
* route replay broken after service restart due to cancelled singleton scope ([c4bb83c](https://github.com/shortcuts/locationjoystick/commit/c4bb83c1ff19c807109eb8ab5cb865e7417ea825))
* share ephemeral waypoints via EphemeralReplayController.pendingWaypoints ([606c513](https://github.com/shortcuts/locationjoystick/commit/606c51335064854125b0049ec793d2e1c7573e5f))
* use appropriate zoom level when teleporting to favorites ([4e21c80](https://github.com/shortcuts/locationjoystick/commit/4e21c80cfac77065b5fa28a38bd2778e73300368))

## [0.4.1](https://github.com/shortcuts/locationjoystick/compare/v0.4.0...v0.4.1) (2026-06-04)


### Bug Fixes

* different build ([76cecef](https://github.com/shortcuts/locationjoystick/commit/76cecefe35266e96f3f5380536d7ec9f429d6240))

## [0.4.0](https://github.com/shortcuts/locationjoystick/compare/v0.3.0...v0.4.0) (2026-06-04)


### Features

* add deep link support for opening coordinates in map ([054723c](https://github.com/shortcuts/locationjoystick/commit/054723cac007c95ea7bd0d1b7963d6c69a75a507))
* add followRoads parameter to EphemeralReplayController.addWaypoint() ([0e61de0](https://github.com/shortcuts/locationjoystick/commit/0e61de02058d1f163c504b045986ede7d2518de2))
* add hot locations toggle to favorites settings ([adb87e5](https://github.com/shortcuts/locationjoystick/commit/adb87e55f75dc41e75ce719940ead012c104dd97))


### Bug Fixes

* clear road-walk trace when walk is stopped ([2f0dbe9](https://github.com/shortcuts/locationjoystick/commit/2f0dbe940f7f34a07f012e5ef43a16d45ca5d514))
* clear routeTrace when stopping walk to remove polyline overlay ([bc21fc7](https://github.com/shortcuts/locationjoystick/commit/bc21fc73db607fb65359620dd18594db7d753d6b))
* cooldown ticker, keyboard autofocus, and map navigation ([0cdd692](https://github.com/shortcuts/locationjoystick/commit/0cdd69256f83affb06728151b417ea4e2986a02a))
* deep link uses SharedFlow(replay=0) to prevent redelivery on resubscription ([1e73d4c](https://github.com/shortcuts/locationjoystick/commit/1e73d4cc32a56ff174f2b393c861963116fc39ce))
* fold roamingDefaults into applySnapshot for atomic DataStore save ([b47460f](https://github.com/shortcuts/locationjoystick/commit/b47460f1007d4c8e05f9dc9e4c5a227de881b46f))
* move convertMsToDisplay to companion object for test access ([9bbcbaf](https://github.com/shortcuts/locationjoystick/commit/9bbcbaf2c973f5c4fada069db709035c06ad2a15))
* persist last location when service is killed externally ([6f125a9](https://github.com/shortcuts/locationjoystick/commit/6f125a980e02adfe1235c09fbb101e1f2d04fe48))
* preserve followRoads flag through ephemeral replay waypoint chain ([1ce2857](https://github.com/shortcuts/locationjoystick/commit/1ce2857925ff1bdb00a210cd533129b1c96178dd))
* release mechanism ([099c355](https://github.com/shortcuts/locationjoystick/commit/099c355f3c02ef15627e07c4ee977b716429cb49))
* remove hardcoded 15.0 display-unit cap from speed profile input ([7f420de](https://github.com/shortcuts/locationjoystick/commit/7f420de645501de5f239f2b9127b6a19f51243e4))
* roaming return-to-start should use half distance for outward journey ([588a02b](https://github.com/shortcuts/locationjoystick/commit/588a02b42421a1c3a96706717891216d848798c7))
* roaming sheet text renders white in widget overlay ([2e04939](https://github.com/shortcuts/locationjoystick/commit/2e049391d906f55d0276253ddd326514be13b6e6))
* show cooldown badge immediately in widget map search results ([dcbc464](https://github.com/shortcuts/locationjoystick/commit/dcbc464debc2a3b29db8dab91b6eb9507f932a37))
* show cooldown sheet when search result selected on map ([651748a](https://github.com/shortcuts/locationjoystick/commit/651748a36acdc54f8d00bf741a51149b998894e1))
* update test files to match refactored constructor signatures ([17c2a9d](https://github.com/shortcuts/locationjoystick/commit/17c2a9d795c3a945a70bc33670cbd1b33703fbdd))
* use ID-based lookup in upsertHotLocations instead of name ([635333e](https://github.com/shortcuts/locationjoystick/commit/635333e31f10339f2b48c06166f45d939697bf9c))
* widget map close returns to previous app instead of home screen ([884184c](https://github.com/shortcuts/locationjoystick/commit/884184c28ad0d2d7f78e0bd7b915afc92a4b05fb))
* widget map panel restore previous app on action and show keyboard ([f6b4a47](https://github.com/shortcuts/locationjoystick/commit/f6b4a47c4ff611b853421f58ea8a07c24582028b))
* widget map roaming text visible on dark background ([e1b0817](https://github.com/shortcuts/locationjoystick/commit/e1b08171faf3d2de5541758cb2a422f27b80c5ef))
* widget map shows anti-cheat cooldown and keyboard for favorites ([d443851](https://github.com/shortcuts/locationjoystick/commit/d443851cef29d61ea03a0df953ceb7130ec4276b))

## [0.3.0](https://github.com/shortcuts/locationjoystick/compare/v0.2.0...v0.3.0) (2026-06-02)


### Features

* **widget:** harmonize floating map roaming sheet and favorites list ([1cc66bf](https://github.com/shortcuts/locationjoystick/commit/1cc66bf0b873e91985bdbdf60e8bc9cf1e9f24a9))
* **widget:** play-button pattern for favorites in floating widget ([7619081](https://github.com/shortcuts/locationjoystick/commit/76190815c15dfbae971ec6fa52af2701efc78868))


### Bug Fixes

* **ci:** upload per-ABI APKs to GitHub Release ([13fc9b4](https://github.com/shortcuts/locationjoystick/commit/13fc9b429b304d62a5c18161681d72137b0da89a))
* **joystick:** correct overlay gravity so drag moves correctly ([71c4ae9](https://github.com/shortcuts/locationjoystick/commit/71c4ae990d20d98323fb937d2dc529d90b1ac26b))

## [0.2.0](https://github.com/shortcuts/locationjoystick/compare/v0.1.0...v0.2.0) (2026-06-02)


### Features

* **app:** expand AboutScreen credits with full OSS library list ([eeaed37](https://github.com/shortcuts/locationjoystick/commit/eeaed370cf004bc2296e0a98223f12c2a8db3346))
* **core/common:** add DOCS_URL and ACKNOWLEDGEMENTS_URL constants ([3381de9](https://github.com/shortcuts/locationjoystick/commit/3381de96e8c12cf876e4def6169208df83d45b5b))


### Bug Fixes

* zoom to DEFAULT_ZOOM when panning to favorite ([bf28cb6](https://github.com/shortcuts/locationjoystick/commit/bf28cb6b74bb2ceeadba528311483a7b44e185a0))

## [0.1.0](https://github.com/shortcuts/locationjoystick/compare/v0.0.1...v0.1.0) (2026-06-02)


### Features

* add append to route ([c768ac4](https://github.com/shortcuts/locationjoystick/commit/c768ac4482b4ac73eab6d3ba5a2a50b4d91c2dae))
* add cooldown overlay + fix teleport persistence bugs ([d052a2c](https://github.com/shortcuts/locationjoystick/commit/d052a2cb91e2ccaae431b8a798337c7952bfb384))
* add dev mode build with bypasses ([5679651](https://github.com/shortcuts/locationjoystick/commit/5679651a593d014c84b67b60c16ab4910f242fe5))
* add gpx import test ([6e0f421](https://github.com/shortcuts/locationjoystick/commit/6e0f4212ecdf2c28cd7ef76fbbb5009f7e861637))
* add idle screen ([4e7d61c](https://github.com/shortcuts/locationjoystick/commit/4e7d61cb7ff61753cea1c7dad83a479d4c029f65))
* add last remembered location ([1805f43](https://github.com/shortcuts/locationjoystick/commit/1805f43e24d6d58fe664b68c4054080a79e894a0))
* add new floating widget ([31461b7](https://github.com/shortcuts/locationjoystick/commit/31461b75f490ab755bdb2a83b3d250ab1542c5e7))
* add overlay widget ([a95f75f](https://github.com/shortcuts/locationjoystick/commit/a95f75fc268ed71642e7c3ea1072a8f727c91c18))
* add QR export ([356ae0b](https://github.com/shortcuts/locationjoystick/commit/356ae0bd89bb1a3f1eeec5f5705d7233044755b4))
* add recent searches ([010699d](https://github.com/shortcuts/locationjoystick/commit/010699daf2e65c0d6b6a0f177311bff582e92b6c))
* add screenshot gallery script ([c00d8a2](https://github.com/shortcuts/locationjoystick/commit/c00d8a257804fa277683bca05c0bfa37cb193642))
* admod ([982d216](https://github.com/shortcuts/locationjoystick/commit/982d216ec7b13d3a20a65372d832cff49c5be106))
* bootstrap ([8c1a303](https://github.com/shortcuts/locationjoystick/commit/8c1a3032da1c8032b9acea1c9522ef46b5850499))
* configure jitter ([0957761](https://github.com/shortcuts/locationjoystick/commit/09577612571c00a6d1de7ebfb5213b76f071216f))
* display roaming in floating widget ([1680d2c](https://github.com/shortcuts/locationjoystick/commit/1680d2c34acf84d615018d67d3c39c6a74786ba9))
* **docs:** add wiki GitHub Pages site ([76f316d](https://github.com/shortcuts/locationjoystick/commit/76f316d174d9881074eb1d17492d510fe9c3f94f))
* **elevation:** configurable sensor jitter + human altitude offset ([4c8e850](https://github.com/shortcuts/locationjoystick/commit/4c8e850d385b7709d4a7adf42d3de77b51b4a7d7))
* **experimental:** add root-only elevation controls widget feature ([e80d17a](https://github.com/shortcuts/locationjoystick/commit/e80d17a0a1028d188c7989145422ed6bd75ac5aa))
* fade animations ([f5ffcb8](https://github.com/shortcuts/locationjoystick/commit/f5ffcb869f9025d7ee362bba41b9f9a055b6ec14))
* **favorites:** show cooldown hint on favorites list and map picker sheet ([0e794c9](https://github.com/shortcuts/locationjoystick/commit/0e794c93347930c0362381fc560dfce2988ccc69))
* floating window ui ([7688e06](https://github.com/shortcuts/locationjoystick/commit/7688e0612bd3e01fa3563f312fb067dd66a8c3d3))
* GPS spoofing realism parity — bearing hold, altitude walk, warmup envelope, satellite extras, suspended mocking ([8795802](https://github.com/shortcuts/locationjoystick/commit/8795802c6849b518688b7fb75044ffc1e28148f9))
* **gps:** jitter ([8a43910](https://github.com/shortcuts/locationjoystick/commit/8a439100220e0b80be4f0aa49f0024d9ab68892c))
* icon and onboarding needs ([1f2a30f](https://github.com/shortcuts/locationjoystick/commit/1f2a30f85c4044be5c7e8f9a931d751e358fb874))
* icons ([b25b07a](https://github.com/shortcuts/locationjoystick/commit/b25b07adfc6df42924e415453a76875c865faf24))
* import gpx ([624f782](https://github.com/shortcuts/locationjoystick/commit/624f782e16433b92b8d356f0a278d4ef56f71e8d))
* info page ([d3dddc2](https://github.com/shortcuts/locationjoystick/commit/d3dddc21cf43a0b8482fe7b8833a5aa41afaca98))
* input for roaming ([f4cd3af](https://github.com/shortcuts/locationjoystick/commit/f4cd3af0287a42e20352cf99b5e67832f6df5de4))
* issueS ([0b59300](https://github.com/shortcuts/locationjoystick/commit/0b59300cd65152bf6de944b8884ab930c1daceaf))
* iterate on map routes and topbar ([003b1bc](https://github.com/shortcuts/locationjoystick/commit/003b1bc8490e51114c530bc079cbb54e1def5453))
* iterate over GPS spoofing ([afcb67a](https://github.com/shortcuts/locationjoystick/commit/afcb67a2b8e06d9b437a48e1cb3a4ff598e50055))
* iteration 2 - settings ui, language audit, speed units ([e6a7351](https://github.com/shortcuts/locationjoystick/commit/e6a7351e58dd553dbad16e6fa6cdef6ba8581e22))
* **jitter:** bearing-aware lateral jitter for moving mode ([4d903db](https://github.com/shortcuts/locationjoystick/commit/4d903db81d75056753516c03ed5599264915dbea))
* **joystick:** add lock state to joystick overlay with conditional snap behavior ([d9a1de4](https://github.com/shortcuts/locationjoystick/commit/d9a1de4c4366819cfe0d8bf55fcd86f7b3a7b8cf))
* **location:** add configurable speed variation to GPS jitter ([e43fae8](https://github.com/shortcuts/locationjoystick/commit/e43fae85e3108356b5ce098734d651ecb945ad81))
* make screenshot-gallery.sh fully autonomous with --auto flag ([1413411](https://github.com/shortcuts/locationjoystick/commit/14134112adaa8361e04a46b173f2a0a27401ef35))
* map fixes etc. ([b130f32](https://github.com/shortcuts/locationjoystick/commit/b130f322307c870afa7759fbc324b722c08646fd))
* **map-picker:** add animateContentSize to fix layout shift on point selection ([0cf4364](https://github.com/shortcuts/locationjoystick/commit/0cf4364be86dc436cf19cebd7ee6745de0989429))
* **map:** add walk-here-via-roads option using OSRM ([14480b6](https://github.com/shortcuts/locationjoystick/commit/14480b6dba6aacd4010ca3a0e288e2f63a131025))
* **map:** chain walk taps into ephemeral route replay ([80adb45](https://github.com/shortcuts/locationjoystick/commit/80adb454ef4b682024aedb655b24e923c1bd5f22))
* **map:** collapse walk FAB controls behind expandable toggle ([b6f8409](https://github.com/shortcuts/locationjoystick/commit/b6f84099f84349c19b2f1d225d1e7d53f5f138f5))
* **map:** display current position ([3f555e4](https://github.com/shortcuts/locationjoystick/commit/3f555e4993372ca41154054fe34c5bc373be207d))
* **map:** minimize roaming sheet and add clear-map FAB ([b5b5956](https://github.com/shortcuts/locationjoystick/commit/b5b5956e75d973da03a25eec58d0dc4d3b8dedf4))
* **map:** redesign FABs, unify roaming sheet, add routes FAB ([008cc6f](https://github.com/shortcuts/locationjoystick/commit/008cc6f6e329a28eb9e1fa942688f1c68a828b13))
* **map:** replace speed profile buttons with segmented button row in roaming sheet ([429ccbc](https://github.com/shortcuts/locationjoystick/commit/429ccbc349edfce60ee7406e0e8f9f8b63fff44e))
* **map:** roaming controls collapse by default, expand left on tap ([95870d1](https://github.com/shortcuts/locationjoystick/commit/95870d132bf5907f9767023e039d18f98d6ad98a))
* **map:** routes FAB opens bottom sheet, green icon with pause/stop when active ([0e8c480](https://github.com/shortcuts/locationjoystick/commit/0e8c480af7b35171cfd12097cdeed12def1b1230))
* **model:** replace WidgetFeature with action enum values ([b48a4e3](https://github.com/shortcuts/locationjoystick/commit/b48a4e35bb7ac8c8bf2a9d60aeea02a61468a5ff))
* notify user on walk/route/roaming completion; fix widget map crash ([58e5ba9](https://github.com/shortcuts/locationjoystick/commit/58e5ba9ad11dc55e51a3e5324386db1ba58fffd5))
* **realism:** add bearing noise and cap speed variation at 5% ([f7caf38](https://github.com/shortcuts/locationjoystick/commit/f7caf382fbe0ed5304285856d121121180a4085f))
* reduce app size ([d8af36f](https://github.com/shortcuts/locationjoystick/commit/d8af36fdab74cdf32d06eac20af0cf30cd3bfdff))
* refactor activity state ([0ad8553](https://github.com/shortcuts/locationjoystick/commit/0ad85536d00c395baa049cf22537b1a531bd8fd7))
* release candidate ([3e3e4e1](https://github.com/shortcuts/locationjoystick/commit/3e3e4e1ea6fd0256976babe4697ac80639e755a7))
* roaming ([cb6819c](https://github.com/shortcuts/locationjoystick/commit/cb6819c4795d1fec7507c9195a0f1936255f6a6b))
* roaming line tracing ([e53b1a4](https://github.com/shortcuts/locationjoystick/commit/e53b1a440fd8b6e0e8d9a10d41f7c1bc8b3e33fe))
* **roaming:** add Generate button to preview route before starting ([075cc98](https://github.com/shortcuts/locationjoystick/commit/075cc989e77bd60436945efa583e3ae885848e55))
* **roaming:** green icon + pause/stop controls when roaming active ([9ec3def](https://github.com/shortcuts/locationjoystick/commit/9ec3def629bbd0bfe62db9c8e906c90d48b4f10f))
* **routes,favorites:** replace MoreVert with Add icon, add sort toggle button ([c6089bf](https://github.com/shortcuts/locationjoystick/commit/c6089bf3821b1d81a4eef43fc757bb41c078f610))
* **routes:** add "from map follow roads" option to create menu ([4824ed6](https://github.com/shortcuts/locationjoystick/commit/4824ed60e4ebce3e2163db9c423ab9dd24251322))
* **routes:** add GPX import with file picker and async callback ([35e4b5b](https://github.com/shortcuts/locationjoystick/commit/35e4b5b57f2eccd11e8b6fc8c62ce9f7cda465f8))
* **routes:** add overflow menu with delete action to route detail screen ([ff9d246](https://github.com/shortcuts/locationjoystick/commit/ff9d24638d3b3aa7eaf547e46d41f9b47364be54))
* **routes:** improve feature set ([d29e247](https://github.com/shortcuts/locationjoystick/commit/d29e2477c437b3d2acee7bb750f1f914c0d6518a))
* **routes:** replace replay dropdown with start dialog ([dc119f1](https://github.com/shortcuts/locationjoystick/commit/dc119f1127fe6b76c33902c49c8d4e229aac3d47))
* **routes:** route replay mode dropdown — one-way, return, loop, reverse ([623b9d5](https://github.com/shortcuts/locationjoystick/commit/623b9d59993cb129e28162b09daaabbd355c429d))
* **routes:** show full start options modal from map and widget ([ad19583](https://github.com/shortcuts/locationjoystick/commit/ad19583e2c54e65541469f9e4e6c4d26eedfcdd6))
* save from current position ([d78956b](https://github.com/shortcuts/locationjoystick/commit/d78956bc3211810540bfd8db4dca25271ba12c24))
* scaffold feature modules (routes, favorites, roaming, settings) and app module with navigation ([71b0f87](https://github.com/shortcuts/locationjoystick/commit/71b0f8702e88da79f05763e82b4533f16084d8f0))
* **screenshots:** capture 13/15 wiki screenshots, fix gallery script for macOS ([3fa113c](https://github.com/shortcuts/locationjoystick/commit/3fa113ce5647653be63a9a264b0c0d4c7d107e25))
* **scripts:** expand screenshot-gallery to 15 canonical outputs ([ead07a0](https://github.com/shortcuts/locationjoystick/commit/ead07a0286fdc02e43581174afed86fc186f3417))
* **services:** wire overlay auto-start/stop to spoofing state ([19db6e0](https://github.com/shortcuts/locationjoystick/commit/19db6e08cce88454bbdb2ae5dbcc106f55db2baa))
* **settings:** add draft tracking and dirty state detection for unsaved changes ([ed8cab5](https://github.com/shortcuts/locationjoystick/commit/ed8cab5efd624fdd5e2c4baca5d59da4e532a8a2))
* **settings:** add global save/discard FAB and buttons for dirty state ([c29cfd3](https://github.com/shortcuts/locationjoystick/commit/c29cfd3b7c76d48ba3f84bfe9aefa976dfee26c7))
* **settings:** add snackbar feedback for errors/success with bug report action ([ef4a1b8](https://github.com/shortcuts/locationjoystick/commit/ef4a1b866dbe6441cfd1d033395e7584d8cc21d0))
* **settings:** icons, descriptions, and elevation jitter improvements ([a46b232](https://github.com/shortcuts/locationjoystick/commit/a46b23221cb61a9da2f2556efbe48b85f4853359))
* **settings:** replace DataManagementSection with top-bar download/upload icon menus ([9e86382](https://github.com/shortcuts/locationjoystick/commit/9e86382fd960d92a60cb68317502dc5a9335c8f8))
* **settings:** update widget config section for new WidgetFeature values ([50028e9](https://github.com/shortcuts/locationjoystick/commit/50028e9941a01aafdb74eb2d1c05c9dfb5130a1b))
* **settings:** YAMLA all_routes/favorites import + anonymized fixtures ([057ffa5](https://github.com/shortcuts/locationjoystick/commit/057ffa50c070f441427c1d879332593affdc04c1))
* **sort:** apply persisted sort order in map bottom sheet and floating widget ([d88a464](https://github.com/shortcuts/locationjoystick/commit/d88a4640503ea0aa89aec31b651b5c84daa440e2))
* **sort:** persist routes and favorites sort order across restarts ([a3c04a5](https://github.com/shortcuts/locationjoystick/commit/a3c04a542c02f15fce3918cc6e1fbaa84fe2d548))
* store speed unit ([d8a60cb](https://github.com/shortcuts/locationjoystick/commit/d8a60cbee4650a796cd878f9289ca9ad3d5445fc))
* **tablet:** fix overlay positioning after rotation and improve large-screen layouts ([3493297](https://github.com/shortcuts/locationjoystick/commit/3493297d6cd321f97a6fcc981acde180b3250d5e))
* trace on route creator ([55cf883](https://github.com/shortcuts/locationjoystick/commit/55cf88367a3d59700beb8c8d77e0b7926f0d5590))
* trace route ongoing ([1d2263a](https://github.com/shortcuts/locationjoystick/commit/1d2263a700675a760abde575d0764053acd625b0))
* treat walkTo as virtual routes ([3b6fe2a](https://github.com/shortcuts/locationjoystick/commit/3b6fe2a87725826abf4998a7132af93ed03c6865))
* **widget:** auto-close floating view after favorite or route action ([039f727](https://github.com/shortcuts/locationjoystick/commit/039f727551d8b2b55684d55ce355425d38fb554e))
* **widget:** expose pause/resume for roaming in floating widget ([91ecf2b](https://github.com/shortcuts/locationjoystick/commit/91ecf2b191077205ac3755b1849cd1518d6389bb))
* **widget:** extract elevation controls to standalone overlay ([bff26e1](https://github.com/shortcuts/locationjoystick/commit/bff26e14043c1f1eae4d9402149862ffb35e10a4))
* **widget:** rebuild panel UI with action buttons + FavoriteRepository ([3629d7a](https://github.com/shortcuts/locationjoystick/commit/3629d7aaf29824449d046f179897fc36f4735695))
* **wiki:** add GitHub star button with live counter to sidebar ([0b17f4a](https://github.com/shortcuts/locationjoystick/commit/0b17f4a2bcdd33528532c8d7d5ec1dd62d0e9657))
* **wiki:** redesign docs site with dark theme and sidebar nav ([339f0dc](https://github.com/shortcuts/locationjoystick/commit/339f0dc9a89d15aebde3715e66fd7bac250ac086))
* work on issues plan ([a73e3e0](https://github.com/shortcuts/locationjoystick/commit/a73e3e05ab8c6127f8fd5cc923b81a7bee5e1929))
* yamla and gps joystick import logic ([260ba2f](https://github.com/shortcuts/locationjoystick/commit/260ba2f7374a5feb65838cb364158421a5545b00))


### Bug Fixes

* **a11y:** replace Color.White with LjBg on colored icon buttons ([eb5b78b](https://github.com/shortcuts/locationjoystick/commit/eb5b78b66605bc1de749221e7332d2e89dc6c1c4))
* about links ([f5072d9](https://github.com/shortcuts/locationjoystick/commit/f5072d92b2214bd55c679c56caacd385d1de6c94))
* **about:** left-align text, center icon only, add version, drawer nav ([3604196](https://github.com/shortcuts/locationjoystick/commit/3604196aaf1f12f7e95e64f99f5f73313190f50a))
* add topbar in route screen ([08ec039](https://github.com/shortcuts/locationjoystick/commit/08ec0399cb1a41e4b672f0281969928bf0515116))
* allow drag ([6d4a1b6](https://github.com/shortcuts/locationjoystick/commit/6d4a1b69f6c94464e3facc5a823e771219695b99))
* build ([d831bb0](https://github.com/shortcuts/locationjoystick/commit/d831bb059f4f20fd0c7aba152d6a3e92a312e3c8))
* button UX ([e879479](https://github.com/shortcuts/locationjoystick/commit/e8794798619da8b2de945e4200a98f1cfa19ad8e))
* buttons ([ce01c95](https://github.com/shortcuts/locationjoystick/commit/ce01c951f065600af912bf8e70285aa4ed835a2b))
* buttons on map ([70f52ad](https://github.com/shortcuts/locationjoystick/commit/70f52ad94f9dc67b03147a4f23bf3dfb0df1571c))
* ci and add unit tests ([d472ddb](https://github.com/shortcuts/locationjoystick/commit/d472ddb44cfc2d193bf8f099512eb9b002b7bfa3))
* circular deps ([ef47888](https://github.com/shortcuts/locationjoystick/commit/ef4788814419bf404ea37e9b9ac3857d46ad71dd))
* color text ([b157dd8](https://github.com/shortcuts/locationjoystick/commit/b157dd8b365658dd12d516f1f735aee9d15bc2ae))
* compile issue ([5e7dbcf](https://github.com/shortcuts/locationjoystick/commit/5e7dbcf68dd01ddbc791cd434a19c5d673a45909))
* confirm deletion modal ([0986fb6](https://github.com/shortcuts/locationjoystick/commit/0986fb6ae00cb42363ec8c76b7d7903ada7fdbad))
* crash and build ([823fcba](https://github.com/shortcuts/locationjoystick/commit/823fcbac65e9fa1fa5031aa7c02624e027dbd754))
* crash map screen ([5723478](https://github.com/shortcuts/locationjoystick/commit/5723478a103d68a37e1e964624861f64ada73c1b))
* crash on map open + avoid regressions ([34a0400](https://github.com/shortcuts/locationjoystick/commit/34a0400f959c382b62c5c0c5f01e45a40fdcbaa1))
* crash on start ([1e70982](https://github.com/shortcuts/locationjoystick/commit/1e7098220ce76c696958496a5cdfc269176d3285))
* crash widget ([fb10079](https://github.com/shortcuts/locationjoystick/commit/fb10079bd0422e0ed05097bcfaaea20477996a61))
* default jitter ([f7382ad](https://github.com/shortcuts/locationjoystick/commit/f7382ad185980f1ca65983b554b539085acc4987))
* default speed ([0de2e4a](https://github.com/shortcuts/locationjoystick/commit/0de2e4a14934886aa04c7440912c4dd0e0c58355))
* do not display joystick on start ([5a260a9](https://github.com/shortcuts/locationjoystick/commit/5a260a9016b97effc09fc8a609147ae57a6f448b))
* do not stop app on route end ([56c44f7](https://github.com/shortcuts/locationjoystick/commit/56c44f77437dc37f132ddb281db887070a3532a4))
* do not stop app on route end ([0a9a1fa](https://github.com/shortcuts/locationjoystick/commit/0a9a1fa4877034412878cf78b8ccba9ef0def0ba))
* double crash map ([a3607c4](https://github.com/shortcuts/locationjoystick/commit/a3607c4028cea4cbb4c211e34ab497b519a3d24d))
* double speed move ([250d784](https://github.com/shortcuts/locationjoystick/commit/250d784108432306bf4bcabb209f40e3b0867f9b))
* drawer layout ([411461f](https://github.com/shortcuts/locationjoystick/commit/411461fe6d3a54454e470d80a3680fbf4b0934fe))
* drawer width ([fa6cf16](https://github.com/shortcuts/locationjoystick/commit/fa6cf16e220eab45968099773badd8d83c8cbcd6))
* drawing line ([80e405c](https://github.com/shortcuts/locationjoystick/commit/80e405cbe005a5bc4d1a4d55f8b292896a817adc))
* **elevation:** always enable checkbox, handle root grant failure on save ([4e2e2fb](https://github.com/shortcuts/locationjoystick/commit/4e2e2fbb4b527044b956187b75f42fc48ccdbb07))
* **elevation:** detect root via filesystem check, not su execution ([5712a19](https://github.com/shortcuts/locationjoystick/commit/5712a192e8b664401431b999408445009be97b36))
* **elevation:** remove broken pm grant, red subtitle, graceful injection failure ([d0a3b18](https://github.com/shortcuts/locationjoystick/commit/d0a3b18ebdbb07ce312c3ca1e9b34afe8c77f6c6))
* emit completion on resume-to-finish route replay; clean up ISSUES.md ([2411009](https://github.com/shortcuts/locationjoystick/commit/2411009ea0908a8a2d68e6fe6412dbfb1e36893a))
* export jitter ([e262954](https://github.com/shortcuts/locationjoystick/commit/e26295483537f6aff03785a19fa97f83ee44a5ed))
* export routes and favorites ([abc3d8e](https://github.com/shortcuts/locationjoystick/commit/abc3d8eb79ab243aa5edbf1e9b6e18d8806fe8e8))
* favorite map picker ([945fb4d](https://github.com/shortcuts/locationjoystick/commit/945fb4d0c29f658c43a62f839c4c24c26c661eb8))
* **favorites:** wire onTeleport on row tap and correct scaffold title ([77bf5cc](https://github.com/shortcuts/locationjoystick/commit/77bf5cc175058b245acf5d6992b41a2cb79f934b))
* floating map screen ([487a39f](https://github.com/shortcuts/locationjoystick/commit/487a39fb2d50eaa22e33fb08cae763b51fa0484e))
* floating map UX — action sheet on search, 80% sheet height, roaming handle ([f9f8489](https://github.com/shortcuts/locationjoystick/commit/f9f8489575bfb4a8c9040cfb1e9abe3754faffb8))
* floating widget service ([6804e78](https://github.com/shortcuts/locationjoystick/commit/6804e78eb05eab3c394f04e53f311c56669809db))
* floating widget size ([05757a3](https://github.com/shortcuts/locationjoystick/commit/05757a3ec1fb8514ebc87d91264de8915a34df12))
* floating widget style ([42912df](https://github.com/shortcuts/locationjoystick/commit/42912df5d0427b5fe2c06c9a845ed8f1d34f91b5))
* floating widgets ([fc9f043](https://github.com/shortcuts/locationjoystick/commit/fc9f0436142448517430461d710baf25fad26a64))
* format ([39c55e6](https://github.com/shortcuts/locationjoystick/commit/39c55e6ed185ee9fe2c1a5b44f30eea4834678d5))
* format ([831b465](https://github.com/shortcuts/locationjoystick/commit/831b4659766bff684b486f6e57465e475dc3f411))
* format and lint ([ce07dce](https://github.com/shortcuts/locationjoystick/commit/ce07dce25ff4a86bec6ed16b9f38f473ab40b59d))
* GPS realism and jitter correctness ([67dc617](https://github.com/shortcuts/locationjoystick/commit/67dc61774c529a9e150ecedd4873de74c8a1a109))
* gravity for widget ([44f3115](https://github.com/shortcuts/locationjoystick/commit/44f311559751a88f354c58177409cc3db3592fce))
* harden concurrency, lifecycle, and correctness across services ([a2f8b19](https://github.com/shortcuts/locationjoystick/commit/a2f8b198f480e6043dd9fc12bc4a4ea14ffbbeeb))
* harden screenshot-gallery.sh --auto route seeding ([9b2f674](https://github.com/shortcuts/locationjoystick/commit/9b2f67411a423f7e639cdf790fe2538a129f4067))
* hide buttons on overlay modal ([b9b3d10](https://github.com/shortcuts/locationjoystick/commit/b9b3d1054952a4bd6ef1ff060967e9e503052d11))
* icon ([d99031d](https://github.com/shortcuts/locationjoystick/commit/d99031d80fb58a5bb76ab2fb0f3abfaaa940e902))
* icon ([9426e1c](https://github.com/shortcuts/locationjoystick/commit/9426e1c794635449bda736616eb41eff4544eaa8))
* icon ([1e7d024](https://github.com/shortcuts/locationjoystick/commit/1e7d024296c2fe510780d2571d52b33e7e5743e2))
* icon display and redirect settings ([1019b80](https://github.com/shortcuts/locationjoystick/commit/1019b80d86792eaee2e08557f101f134542e5af1))
* **icon:** add adaptive icon support to fix white icon on Pixel 5 ([c3afb1e](https://github.com/shortcuts/locationjoystick/commit/c3afb1e9ded8d7e56d3dea248fb97c42291588c9))
* icons and several UX issues ([56a93e9](https://github.com/shortcuts/locationjoystick/commit/56a93e939dcf3f47b5b55f48948779da019d5973))
* import ([9f8d9f7](https://github.com/shortcuts/locationjoystick/commit/9f8d9f7941c275052e48cc486085cfa39a1f7c55))
* import from qr ([3afd553](https://github.com/shortcuts/locationjoystick/commit/3afd553fa41d25bb77049a5fc40eeb2ecc553501))
* import from qr ([8a559aa](https://github.com/shortcuts/locationjoystick/commit/8a559aa0b6cd5fd2a6e81a0ede32885c3b4fce33))
* import from qr ([230d2cf](https://github.com/shortcuts/locationjoystick/commit/230d2cf9f7359a7c42f05d6a8f698f0c8e936082))
* info screen ([ff2ee99](https://github.com/shortcuts/locationjoystick/commit/ff2ee99c6cab722bc257344689f30deda56a26f7))
* info screen centering ([f41fcec](https://github.com/shortcuts/locationjoystick/commit/f41fcec4f1f62be43d46d62a8f5d954fefb61dca))
* info screen consistency ([bf17f85](https://github.com/shortcuts/locationjoystick/commit/bf17f8571f00ccbda4bf4b8c1adcd8a062e4c571))
* initialize MapLibre in Application.onCreate to prevent crash ([ffb43cd](https://github.com/shortcuts/locationjoystick/commit/ffb43cdd6100865e7a5acabcdd0f3acb366a115a))
* issues.md ([26d404d](https://github.com/shortcuts/locationjoystick/commit/26d404d546e977d0f8095d7100ae61eabed8c498))
* jitter ([f2e4f74](https://github.com/shortcuts/locationjoystick/commit/f2e4f742335fd09dbfa08e2cd5f33973babec3d5))
* jitter spacing ([ec37a61](https://github.com/shortcuts/locationjoystick/commit/ec37a61398b497b8c06c9b8a931cb5c6a6ef01e9))
* joystick knob stays inside circle; drag from outer ring ([997c672](https://github.com/shortcuts/locationjoystick/commit/997c6724b62f21ec19e621e7896275fd930434d3))
* joystick stuff ([96e593d](https://github.com/shortcuts/locationjoystick/commit/96e593d784a65295c007a4244c06cb3485bdaa83))
* layout overlay ([e9066d1](https://github.com/shortcuts/locationjoystick/commit/e9066d144530fb1ca9b4bb8902f0a27098f32204))
* lint ([e0f6293](https://github.com/shortcuts/locationjoystick/commit/e0f6293d338af2ce16c9506ff0e5c56018481de3))
* lint ([2c8e9a2](https://github.com/shortcuts/locationjoystick/commit/2c8e9a2be8459db507bb267c70378ea34cecfb71))
* lint ([adbf198](https://github.com/shortcuts/locationjoystick/commit/adbf198f9aca6a34f13d17a03ff8817fed0f4f1a))
* lint ([08f5274](https://github.com/shortcuts/locationjoystick/commit/08f5274a7a26564e6ba36b9da1071dadc6840ab0))
* lint ([8fdfdfa](https://github.com/shortcuts/locationjoystick/commit/8fdfdfaa0f2d39907f426f9f2c4953dd25febfe7))
* lint ([bdfc3f1](https://github.com/shortcuts/locationjoystick/commit/bdfc3f1f72549e3178dfefba40faeaf8ee06abf9))
* lint ([271555d](https://github.com/shortcuts/locationjoystick/commit/271555d34a89e6e9284c76a280f35d9d6aa0ee88))
* lint ([86df6a3](https://github.com/shortcuts/locationjoystick/commit/86df6a352e93b6e9e92f052c1e9cc6424e8b9692))
* lint again ([74695c1](https://github.com/shortcuts/locationjoystick/commit/74695c141f6359d499580b3be7930745ebdb4d02))
* lint again again ([3edb446](https://github.com/shortcuts/locationjoystick/commit/3edb446bc62cd1c73a9d13c5fc9ffb93426d3f58))
* **lint:** rename _elevationMode to elevationModeFlow ([f37090d](https://github.com/shortcuts/locationjoystick/commit/f37090daa34041f9f0d8252ad0ea61448b3c7d6c))
* listed issues ([4b042af](https://github.com/shortcuts/locationjoystick/commit/4b042af115e3b10e0e81b8e662896bbfd000d13e))
* location changes ([078da08](https://github.com/shortcuts/locationjoystick/commit/078da089327340d3c0ab0c197f4be0069a1302b0))
* locked joystick ([0bf028a](https://github.com/shortcuts/locationjoystick/commit/0bf028a231fc35450c6f948498be54211dbed565))
* make qrChunksReady public to satisfy ktlint backing-property-naming rule ([ab41688](https://github.com/shortcuts/locationjoystick/commit/ab41688dafc9a260581b5b75695e0b100ab23bc9))
* map open ([662d2e8](https://github.com/shortcuts/locationjoystick/commit/662d2e804b44fc81757ee8cb67be270538ebbddd))
* map picker top app bar ([89df34b](https://github.com/shortcuts/locationjoystick/commit/89df34b2ee0f4ca39abcdc3e81e97c3862746510))
* map screen lines ([f08a67e](https://github.com/shortcuts/locationjoystick/commit/f08a67eb7ca213c9579332e739db28663dad6881))
* map view model and navigation ([51772b0](https://github.com/shortcuts/locationjoystick/commit/51772b0155e759b37e23a1fc8ceaa2ac51df1984))
* **map:** align floating map FAB order with main map (spoof at bottom) ([0db7f7b](https://github.com/shortcuts/locationjoystick/commit/0db7f7b440539c76baa9b17741a5610053749619))
* **map:** clear roaming preview on map tap/walk actions ([6e6357f](https://github.com/shortcuts/locationjoystick/commit/6e6357f898c4a5789bd993fec2bf2f92cb01a03c))
* **map:** harmonize ([3d58597](https://github.com/shortcuts/locationjoystick/commit/3d58597dee78b75920dff518a85eb65917bbf6a8))
* **map:** hide walk-here/teleport confirmation during ephemeral replay ([1e310ad](https://github.com/shortcuts/locationjoystick/commit/1e310ad130dfe3c91f758ecfecf6f1909f23874e))
* **map:** make picker at the bottom ([d391121](https://github.com/shortcuts/locationjoystick/commit/d391121ec2c35303dab7db880e2ec5b0db941bdb))
* **map:** restore both Walk here and Walk here via roads options ([e3135ce](https://github.com/shortcuts/locationjoystick/commit/e3135ce4d35daf6a6f6819609deea7b75a22ab75))
* **map:** roaming FAB expands left with correct icon colors ([8731b9e](https://github.com/shortcuts/locationjoystick/commit/8731b9e60a60c6a6dae556cc4f4c95ee71947b19))
* **map:** use withSource/withLayer on Style.Builder ([8a89b20](https://github.com/shortcuts/locationjoystick/commit/8a89b207c5013890532eeac5cd08ceaf9f3007c5))
* more ([5d29b6c](https://github.com/shortcuts/locationjoystick/commit/5d29b6c941c4f5c81ad5970b7497dc37b1dc9109))
* more lint ([f9027f9](https://github.com/shortcuts/locationjoystick/commit/f9027f9da9c77e7cc89da0dba1e3c1c2a8b1fe44))
* more MORE lint ([266a570](https://github.com/shortcuts/locationjoystick/commit/266a5709704442fc971229c135774518671028f9))
* move speed ([76addcf](https://github.com/shortcuts/locationjoystick/commit/76addcf4459fa11846d84a059553979b0084af07))
* multiple floating widget issues ([33a8f90](https://github.com/shortcuts/locationjoystick/commit/33a8f90c0eada4726f051c96b9ef69e0dcf522a6))
* navigation floating widget ([748a2de](https://github.com/shortcuts/locationjoystick/commit/748a2de12636108b22ab0702e61f5521dd8246f9))
* onboarding screen debug mode ([a9ba3f4](https://github.com/shortcuts/locationjoystick/commit/a9ba3f4a8f1e7f87e374cd2c2758c7fd65f4fd02))
* overlay display ([c42596b](https://github.com/shortcuts/locationjoystick/commit/c42596b08e06d49464ef5de663fbe4050776962f))
* overlay display ([a903419](https://github.com/shortcuts/locationjoystick/commit/a9034198c0a9f3296435f6e9cb7b8f9ff660774d))
* padding ([41ef402](https://github.com/shortcuts/locationjoystick/commit/41ef402f23557e570ce7ffca9235824f3d34becb))
* pausing route during walk-to-start no longer stops the route ([e03fd22](https://github.com/shortcuts/locationjoystick/commit/e03fd228446d93ef7d12de2d91e97f8b7fef359e))
* **perf:** dispose widget Compose compositions and merge redundant Map flow collector ([a308179](https://github.com/shortcuts/locationjoystick/commit/a3081794dad5d2e72d8deabc87f93c43915c61cf))
* position and route stops ([f7122a8](https://github.com/shortcuts/locationjoystick/commit/f7122a82b216344a266c3efdb3148bc209c0b035))
* properly reset state ([1f93ab3](https://github.com/shortcuts/locationjoystick/commit/1f93ab3eeee75d04cbb6395a85599cb0033f0745))
* QR reader issue ([63e7805](https://github.com/shortcuts/locationjoystick/commit/63e7805df10076d10e1a991db5ef272d81d7d1c3))
* **qr:** allocate full rowStride*height buffer for YUV analyzer ([3880ccd](https://github.com/shortcuts/locationjoystick/commit/3880ccd10c1525e46fccdb4169356f7d1527a668))
* register ([dc27d54](https://github.com/shortcuts/locationjoystick/commit/dc27d546c3e97a25f56c247130bc86f55573d2f3))
* regressions on mock location ([a399a88](https://github.com/shortcuts/locationjoystick/commit/a399a88e4cedd9d05645734c3da7fec01b883987))
* remove false 'no root required' claims from README and wiki ([2cd14e0](https://github.com/shortcuts/locationjoystick/commit/2cd14e076e2097e823b2462741d7fbc4c3ee5799))
* remove spacer ([d7f19e3](https://github.com/shortcuts/locationjoystick/commit/d7f19e399362362073402489a5ae43f0e8100fa9))
* resolve all backlog issues ([19ca4ed](https://github.com/shortcuts/locationjoystick/commit/19ca4edb2f1757ef71c0bb5ef9d6629915a0b961))
* resolve all ISSUES.md backlog items ([50bb920](https://github.com/shortcuts/locationjoystick/commit/50bb920b561a8eed2df7488f2fe226fb480eedf6))
* resolve all open issues — bugs, UI/UX, docs ([2f8e4ba](https://github.com/shortcuts/locationjoystick/commit/2f8e4ba72eb6badef268913d7cd80771386c68f7))
* resolve feature module compilation errors and dependencies ([f7d9b9f](https://github.com/shortcuts/locationjoystick/commit/f7d9b9f67218e5d3dd068b07f35c8c3931fa524e))
* resolve JVM signature clash and compilation errors in widget/joystick binding ([36cf836](https://github.com/shortcuts/locationjoystick/commit/36cf8369040ba3a439168d1ef3523d12ff266d4f))
* restore last known location on app reopen and keep service alive after route stop ([6d589a4](https://github.com/shortcuts/locationjoystick/commit/6d589a43b078a931209c0e8bcdefcac57d25be22))
* returnToInitialLocation no longer doubles roaming distance ([c063c84](https://github.com/shortcuts/locationjoystick/commit/c063c84152a4db617ea70c74019315d7f9f7a8bc))
* roaming defaults now go through draft system and are import/exported ([7c84600](https://github.com/shortcuts/locationjoystick/commit/7c8460058f46c74f5577a5f2c482a64282a87389))
* **roaming:** gate start button on spoofing; floating map shows config sheet ([08b1d9d](https://github.com/shortcuts/locationjoystick/commit/08b1d9d80bef5855ed4073acb50b24acef916a55))
* **roaming:** prevent self-cancellation on every startRoaming call ([92d5bdc](https://github.com/shortcuts/locationjoystick/commit/92d5bdc742edf27b3f3da014119bbf2172abd72f))
* **roaming:** stop roaming when spoofing stops; fix engine scope destroyed on service restart ([da92e3e](https://github.com/shortcuts/locationjoystick/commit/da92e3e14ea006390bb24094bb4bcae9007d08f3))
* **roaming:** use previewed route as first leg on start ([00cb825](https://github.com/shortcuts/locationjoystick/commit/00cb825713bfab8c9918f6cd479b5ae16f558137))
* route and favorite logic ([df86585](https://github.com/shortcuts/locationjoystick/commit/df865855ef090c1dd43789f5c15e50f628f1147b))
* route and map picker logic and joystick wiring ([1ed707a](https://github.com/shortcuts/locationjoystick/commit/1ed707a93d7704cfd315463574cfb6450e2d91f2))
* route drawing on map ([20a553f](https://github.com/shortcuts/locationjoystick/commit/20a553f81aace8e8507867d86f4a177be70cbdae))
* **routes:** disable loop when return-to-location is checked ([f93cfe7](https://github.com/shortcuts/locationjoystick/commit/f93cfe7692d017c410557bdad07db62d9d0c2dd6))
* **routes:** fix name reset bug, discard/save topbar, remove delete icon, delete empty route ([27a2ef9](https://github.com/shortcuts/locationjoystick/commit/27a2ef9ff8f214ea8c683458fdd4cd6b75d5c3f1))
* **routes:** map LatLng to Waypoint in GPX import with orderIndex ([75c9535](https://github.com/shortcuts/locationjoystick/commit/75c9535555d6a4a9af91ab4571de0382ce7e9e38))
* **routes:** style Discard button grey in RouteDetailScreen ([f19d01a](https://github.com/shortcuts/locationjoystick/commit/f19d01a1aac27cf59ce0c825f664d261410f4a2c))
* **routing:** use encoded=true on OSRM @Path to prevent semicolon/comma URL encoding ([9e5e170](https://github.com/shortcuts/locationjoystick/commit/9e5e170cc233ffcd90d8a175920e01e9de55560c))
* search from floating map ([91785f6](https://github.com/shortcuts/locationjoystick/commit/91785f6109a1b4f26064d1181af342bc662cf597))
* search results use explicit onSurface color in floating map ([4b72507](https://github.com/shortcuts/locationjoystick/commit/4b725070a409276479039f268e649094274d3d00))
* seed startSpoofing from DataStore on cold start ([bcf45ac](https://github.com/shortcuts/locationjoystick/commit/bcf45ac1288646d036d7261c941181e74a39dec6))
* settings ([3efe850](https://github.com/shortcuts/locationjoystick/commit/3efe850d804943413ea40b8c9dd0a1c797cb5dcb))
* settings import ([03e098f](https://github.com/shortcuts/locationjoystick/commit/03e098fdaebaef260104cdb69e6fc3b22eda83e5))
* settings screen issues ([47e3eb6](https://github.com/shortcuts/locationjoystick/commit/47e3eb64d975c1e0be9145070002d013949082e2))
* **settings:** jitter inputs side-by-side, topbar Save/Discard ([a618a8e](https://github.com/shortcuts/locationjoystick/commit/a618a8e3a4f4800beebf5a86db522745d427b0c4))
* **settings:** trigger Magisk prompt when enabling elevation controls ([8478cdd](https://github.com/shortcuts/locationjoystick/commit/8478cddb75dbeeb150777215bb8722c1d9c1d14e))
* settingsviewmodel - proper speed profile data flow ([84d3df7](https://github.com/shortcuts/locationjoystick/commit/84d3df77053c6df1aed4e7a382541c0110bf0ccb))
* silent crash and export ([9b1c37f](https://github.com/shortcuts/locationjoystick/commit/9b1c37f27b0e38873b58b742aecf3a71c433e405))
* smaller jitter default ([41a1844](https://github.com/shortcuts/locationjoystick/commit/41a18444389d7fca1db5b192f726712fc15d56ed))
* smoke tests ([ba9217f](https://github.com/shortcuts/locationjoystick/commit/ba9217fc355a51e154894d7a0a1db7ac28e91e40))
* **smoke-test:** update joystick lock label to match SettingsScreen ([4a35c44](https://github.com/shortcuts/locationjoystick/commit/4a35c4492aea0171a45bfed9814bead05092b3e8))
* speed ([a3f4953](https://github.com/shortcuts/locationjoystick/commit/a3f4953367e7e41f8d9334f78c444e7f0277b1db))
* starting location map ([f5b8e8d](https://github.com/shortcuts/locationjoystick/commit/f5b8e8d7425d579f8e2d8474539f0f2e5daa5b89))
* test runner ([90906f4](https://github.com/shortcuts/locationjoystick/commit/90906f4b57da76e1528fd751ad61a32495395d63))
* **test:** remove runTest from NavigateToMapFlowTest synchronous case ([4d006e9](https://github.com/shortcuts/locationjoystick/commit/4d006e9bfc2c92250b78121f53df04757f0cfbcd))
* tests ([b83a212](https://github.com/shortcuts/locationjoystick/commit/b83a21279711961ef810d9e0dcbf678fd5f63cc8))
* tests ([4496e6e](https://github.com/shortcuts/locationjoystick/commit/4496e6e78226f846e6ed87bba566840b9bb7e445))
* tests ([d3a235f](https://github.com/shortcuts/locationjoystick/commit/d3a235f6eba8c45e24e852e03fddf9aae152751f))
* tests ([7325c9f](https://github.com/shortcuts/locationjoystick/commit/7325c9f29b215919ae6dca73ee9c86deb12a65e1))
* tests ([4aae5af](https://github.com/shortcuts/locationjoystick/commit/4aae5afe903cce9e3f7dd8abe3a6580e2e97ec8e))
* text in route screen ([1c28404](https://github.com/shortcuts/locationjoystick/commit/1c28404ab482e53d4b6eb360e1556b53d96e90a4))
* theme ([419f8c9](https://github.com/shortcuts/locationjoystick/commit/419f8c9c30c87963cd5628b656a80e2171a56586))
* theme ([839c7e2](https://github.com/shortcuts/locationjoystick/commit/839c7e2c882d7f58d2b1a7fba842bd61e7bdb97b))
* tracing on floating map ([fd63ce0](https://github.com/shortcuts/locationjoystick/commit/fd63ce0a213873bc231b33abbea8c89ade6be43d))
* **ui:** resolve all UI/UX audit findings ([4d006e9](https://github.com/shortcuts/locationjoystick/commit/4d006e9bfc2c92250b78121f53df04757f0cfbcd))
* unit tests ([bf295ed](https://github.com/shortcuts/locationjoystick/commit/bf295ed0ad3a82d9a1ff6fff697f4c5d956bfb93))
* unwanted crashes ([663febc](https://github.com/shortcuts/locationjoystick/commit/663febcae38a4d009fe64789dbe30b0dcaeb9e09))
* walk to route ([455b42c](https://github.com/shortcuts/locationjoystick/commit/455b42c4b5b65c56fa5e2bb7b2245e6acee460b6))
* widget first drag no longer teleports to top-left ([fc03885](https://github.com/shortcuts/locationjoystick/commit/fc038852899bc5e8adb5e06090bd7dfaded69e2f))
* widget icon fills container; remove create-route-from-map button ([b55163f](https://github.com/shortcuts/locationjoystick/commit/b55163f5fd5510c0f3efd8eeb52173aa734cbdc5))
* **widget:** allow keyboard input in floating map search bar ([dea752d](https://github.com/shortcuts/locationjoystick/commit/dea752d6f915062449e577ed20a83a4bc0a27d27))
* **widget:** clip FAB icon to circle shape ([9933ad8](https://github.com/shortcuts/locationjoystick/commit/9933ad8da675f71f15d38717d0c069ffa29d1dc7))
* **widget:** match start/stop button colors to main MapScreen ([aa00cd1](https://github.com/shortcuts/locationjoystick/commit/aa00cd1cc8183c17aad6456bb57e3b4c189189c3))
* **widget:** preserve walk-to line when adding ephemeral waypoint ([d8d7a9d](https://github.com/shortcuts/locationjoystick/commit/d8d7a9d4ce6618dc3ae54e4ecd599e70b4d8e5c5))
* **widget:** re-apply elevation mode on MockLocationService reconnect ([8ffb0bb](https://github.com/shortcuts/locationjoystick/commit/8ffb0bb1f2db9be79d183778f63531425be9ecba))
* **wiki:** align website design system with app color tokens ([2d6c607](https://github.com/shortcuts/locationjoystick/commit/2d6c607ba3a2b28b67f59d4806cfafe8f47954df))
* write overlay ([030f5d1](https://github.com/shortcuts/locationjoystick/commit/030f5d1ee78ac8886cfadc91f84d705d8220a9e5))
