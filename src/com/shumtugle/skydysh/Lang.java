package com.shumtugle.skydysh;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;

/**
 * The game's words. English is kept here; another language comes as a file of its own among the
 * assets (lang/<code>.txt: one key=value a line, the lines of a text parted by a bar, {n} and
 * {time} filled in), and is used when the phone, or the game alone, is set to it.
 */
final class Lang {
    private static final HashMap<String, String> EN = new HashMap<String, String>();
    private static HashMap<String, String> words = EN;

    static {
        EN.put("brums.few", "{c} brums");
        EN.put("brums.many", "{c} brums");
        EN.put("brief.first", "{kind}||{brums} are out in the streets|with their plates on fire.|Forged plates, overheated."
                + "||Catch each one.|Knock the plate off with the mallet.||{limit} for them all.||Touch to go");
        EN.put("brief.more", "{kind}||{brums} more|with overheated plates.||Catch each one."
                + "|Knock the plate off with the mallet.||{limit} for them all.||Touch to go");
        EN.put("brief.late", "{kind}||Replay job.||New runaways, new places.|The time as far as they ran.||Touch to go");
        EN.put("report.late", "{kind}||Time is up.|Plates off: {caught} of {count}.||Touch to go on");
        EN.put("late.short", "TIME UP");
        EN.put("report", "{kind}||All the plates are off.|The brums are already being|put back together.||Time: {time}"
                + "||Touch to go on");
        EN.put("brief.folder", "{kind}||Find the folder on the roofs.|The helicopter circles over the place."
                + "||Three brums are after it too.|Get there first.||Up a fire escape,|then over the roofs.||Touch to go");
        EN.put("brief.again", "{kind}||Replay job.||Find the folder on the roofs|before the others.||Touch to go");
        EN.put("report.folder", "{kind}||The folder is at the town hall,|in good hands."
                + "||Time: {time}||Touch to go on");
        EN.put("delivery.given", "{kind}||The pickup is in the garage.|Take the wheel.||Touch to go on");
        EN.put("delivery.car", "{kind}||You are at the wheel.|A thumb on the glass is the wheel:"
                + "|aside it turns, up is the throttle,|down the brake.|Stopped, hold it down,|and the pickup backs.||The button on the right gets you out.||Touch to go on");
        EN.put("delivery.factory", "{kind}||The factory is near.|Put the pickup in the yellow bay|at the gate."
                + "|Then get out and go in at the gate:|the loading's console is deep in the stock,|past the crates.||Touch to go on");
        EN.put("delivery.store", "{kind}||The warehouse is near.|Put the pickup in the bay at the gate:"
                + "|the crane takes the crates off.||Touch to go on");
        EN.put("delivery.loaded", "{kind}||The crates are on the bed.||Now to the warehouse,|east of home.||Touch to go on");
        EN.put("heli.sticks", "Helicopter||You are at the controls.|Two rings, under your thumbs.||Left: up to climb, down to sink,"
                + "|aside to turn.|Right: up to go ahead, down to back,|aside to slide.||Let go and it hovers.||Touch to go on");
        EN.put("heli.left", "UP / DOWN|TURN");
        EN.put("heli.right", "AHEAD / BACK|ASIDE");
        EN.put("delivery.done", "{kind}||The job is done.|The crates are at the warehouse.||Head home.||Touch to go on");
        EN.put("puppy.done", "{kind}||The job is done.|The puppy is with the vets.||Head home.||Touch to go on");
        EN.put("folder.done", "{kind}||The job is done.|What was lost is back at the town hall."
                + "||Head home.||Touch to go on");
        EN.put("folder.safe", "{kind}||The folder is yours. It is safe now.||Jump down off the roof"
                + "|and take the papers back|to the town hall, to the secretariat:|they are waiting.||Touch to go on");
        EN.put("folder.hand", "Found it! Thank you.|It goes back to work at once.");
        EN.put("report.lost", "{kind}||Another brum took the folder.||Touch to go on");
        EN.put("lost.short", "TOO LATE");
        EN.put("brief.delivery", "{kind}||Carry four crates|from the factory to the warehouse."
                + "||The pickup will be in the garage.|The factory is west of home,|the warehouse east.||At the factory stop in the bay,|get out and go in at the gate:|clear the way to the console.|At the warehouse, just the bay."
                + "||Touch to go");
        EN.put("report.delivery", "{kind}||Four crates in the warehouse.||Time: {time}"
                + "||Touch to go on");
        EN.put("goal.pickup", "PICKUP");
        // what the word at the top asks this moment: by the job's kind and the word, or the word alone
        EN.put("now.goal.home", "Head home: the mark shows the way.");
        EN.put("now.goal.free", "No job just now. Go home and sit on the sofa: the next is there.");
        EN.put("now.goal.done", "The job is done. Go back home: it is all kept there, and the next job with it.");
        EN.put("now.2.goal.townhall", "The folder is yours. Jump down off the roof and take it to the town hall: north of home, on the main street, in at the middle door.");
        EN.put("now.2.goal.desk", "The secretariat is on the left, through the door in the gilt frame. Go up to the clerk's table and lay the folder on it.");
        EN.put("now.3.goal.pickup", "The duty pickup is at the mark. Go up to it and stand by it: you get in by yourself.");
        EN.put("now.3.goal.factory", "The factory is west of home. Put the pickup in the yellow bay at the gate.");
        EN.put("now.3.goal.store", "The warehouse is east of home. Put the pickup in the bay at the gate: the crates come off by themselves.");
        EN.put("now.3.goal.out", "The pickup stands in the bay. Get out: the button on the right.");
        EN.put("now.3.goal.gate", "Go in at the factory's gate. The loading's console is deep in the stock.");
        EN.put("now.3.goal.console", "The loading's console is behind the glass deep in the stock. If the way is blocked, move the crates. At the console, touch the loading's sign.");
        EN.put("now.3.goal.home", "The crates are in the warehouse. Now home.");
        EN.put("now.4.goal.pickup", "Take the duty pickup: stand by it and you get in.");
        EN.put("now.4.goal.pass", "Drive north, out of town, to the pass. Past the town the pickup keeps to the road's bends by itself.");
        EN.put("now.goal.charge", "A heap blocks the road. The charge is in the bed, in a box held by four bolts. Draw the bolts along their grooves till all are out of their eyes. The slotted disc turns at a touch, if no bolt lies on it.");
        EN.put("now.goal.heap", "The charge is in your hands. Go up to the heap and stand by it: the charge is set, the fuse lit.");
        EN.put("now.goal.away", "The fuse is lit. Stand well clear: it goes off in a few seconds.");
        EN.put("now.goal.village", "The road is open. Drive on to the village.");
        EN.put("now.5.goal.puppy", "The puppy is out at sea, east along the waterfront. Go down to the beach, into the water, and swim: hold a finger down and you swim where you look. Come right up to it and you take it.");
        EN.put("now.5.goal.clinic", "The puppy is with you. Back to the pickup, and drive it to the vets': stop in the yellow bay before the door.");
        EN.put("now.6.goal.pickup", "Get into your pickup: stand by it and you get in. If the rope is tied, tow the brum's pickup to the workshop.");
        EN.put("now.6.goal.quarry", "The quarry is past the pass, east of the road to the village, in the fields. Drive up to the brum's pickup and stop by it.");
        EN.put("now.goal.near", "Drive up to the brum's pickup and stop: your back to his back, a few meters at most. He ties the rope himself.");
        EN.put("now.goal.tying", "The brum is tying the rope: to his pickup and to yours. Touch the screen not to wait.");
        EN.put("now.6.goal.workshop", "Tow the brum's pickup to the workshop and stop in the yellow bay before the gate.");
        EN.put("now.goal.concert", "The concert hall is where the mark points. Go in at the middle doors.");
        EN.put("now.goal.wings", "The door to the wings is on the right, by the stage. In the panel turn the squares till the current reaches every one, then throw the switch. In the dark, the torch comes on by itself.");
        EN.put("now.goal.chair", "The lights are on. Your chair is in the last row, at the end by the left wall. Sit down and the pianist begins.");
        EN.put("now.8.goal.townhall", "The town hall is north of home, on the main street. Go in at the middle door.");
        EN.put("now.8.goal.desk", "The secretariat is on the left, through the door in the gilt frame. A red folder lies on the table inside: go up and take it.");
        EN.put("now.goal.lift", "You have the folder. The lift is across the hall on the right: up to the roof.");
        EN.put("now.goal.seat", "Get into the helicopter beside the pilot; he does the rest.");
        EN.put("now.8.goal.archive", "Take the folder to the archive's back door.");
        EN.put("now.goal.duty", "Lay the folder on the duty clerk's counter at the door.");
        EN.put("now.9.goal.pickup", "A pickup stands at the curb by the archive. Stand by it and you get in.");
        EN.put("now.9.goal.workshop", "Drive to the workshop and stop in the yellow bay before the gate: the skid goes in the bed.");
        EN.put("now.9.goal.archive", "The skid is in the bed. Back to the archive.");
        EN.put("now.goal.skid", "Get out by the pickup: you carry the skid yourself.");
        EN.put("now.goal.copter", "Carry the skid to the helicopter: its right side, the door.");
        EN.put("now.goal.mending", "The skid is going on. Wait.");
        EN.put("now.goal.controls", "Take the controls.");
        EN.put("mend.fly", "{kind}||The pilot has the old skid|and takes it to the workshop|in the pickup.||Take the controls.|Two sticks."
                + "|The left: up to climb,|down to come down, aside to turn.|The right: up to go ahead,|down to go back, aside to go sideways."
                + "|Let go of the left|and it holds its height.||Fly to the town hall's roof,|to the pad with the H.|The town hall is north of home,|on the main street.||Touch to go on");
        EN.put("now.9.goal.townhall", "Fly to the town hall's roof, the pad with the H. Left stick: up to climb, aside to turn. Right: up to go ahead.");
        EN.put("now.goal.crane", "The port is on the waterfront, past the warehouse. By the fence a tower with a ladder: climb it and you are in the crane's cabin.");
        EN.put("now.crane.done", "All in place. The arrow down gets you out of the cabin; the box with the arrow brings new ones.");
        EN.put("now.goal.lab", "The laboratory is on the mountain. From the last street, under the arch, the road goes round it twice.");
        EN.put("now.lab.parking", "At the top, the car park: put the pickup in a free space.");
        EN.put("now.lab.counter", "Go in at the tower's door. At the counter in the lobby they give you the navigator in a box.");
        EN.put("now.lab.car", "You have the box. Take it to the pickup and unpack it: the navigator goes by the wheel.");
        EN.put("now.12.nav.oldtown", "The next group is where the navigator's line leads. Come close enough to be seen, and don't stop.");
        EN.put("now.12.nav.concert", "The next group is where the navigator's line leads. Come close enough to be seen, and don't stop.");
        EN.put("now.12.nav.workshop", "The next group is where the navigator's line leads. Come close enough to be seen, and don't stop.");
        EN.put("now.12.nav.archive", "The next group is where the navigator's line leads. Come close enough to be seen, and don't stop.");
        EN.put("now.12.herd.park", "The next group is where the navigator's line leads. Come close enough to be seen, and don't stop.");
        EN.put("now.herd.pier", "All five groups follow you. Lead them out of town: to the beach, along the spit to the island, to the jetty.");
        EN.put("now.herd.boat", "A yacht at the jetty. Get aboard: away by sea.");
        EN.put("now.herd.light", "Up to the lighthouse: the brums won't go in.");
        EN.put("now.herd.balcony", "Jump off the lighthouse gallery and glide to the hidden balcony over the house's door.");
        EN.put("now.herd.lever", "Behind the balcony a study, a lever in it. Pull it: the bridge on the spit goes up.");
        EN.put("now.goal.light", "The mark shows the crossing. On the post to the right of the traffic going north, a grey box. Go right up to it (it opens) and join the wires, each pair in its colour.");
        EN.put("goal.factory", "FACTORY");
        EN.put("goal.store", "WAREHOUSE");
        EN.put("goal.out", "GET OUT OF THE PICKUP");
        EN.put("goal.gate", "INTO THE GATE");
        EN.put("crates.title", "THE FACTORY'S STOCK");
        EN.put("goal.console", "LOADING");
        EN.put("delivery.shut", "{kind}||No way on:|crates block the way to the console.||Move them. From above you see|which can go where.||Touch to go on");
        EN.put("crates.hint", "Slide the crates along. Clear your way to the door.");
        EN.put("goal.home", "HOME");
        EN.put("goal.free", "HOME, FOR A JOB");
        EN.put("controls.one", "ONE FINGER");
        EN.put("controls.two", "TWO THUMBS");
        EN.put("goal.done", "HOME");
        EN.put("goal.won", "Job done");
        EN.put("kind.7", "Lights in the hall");
        EN.put("goal.concert", "CONCERT HALL");
        EN.put("goal.wings", "TO THE WINGS, THE PANEL");
        EN.put("goal.chair", "TO YOUR CHAIR");
        EN.put("sofa.next", "Home. Progress saved.|The next job:");
        EN.put("home.next", "Home||The next job:");
        EN.put("sofa.list", "Home. Progress saved.|Your jobs:");
        EN.put("home.list", "Home||Your jobs:");
        EN.put("home.sum", "Likes: {sum}");
        EN.put("list", "Your jobs:");
        EN.put("list.stories", "Stories done");
        EN.put("list.back", "Back to the list");
        EN.put("stories.head", "Home||Stories done:");
        EN.put("kind.panel", "Panel");
        EN.put("kind.crates", "Crates in the stock");
        EN.put("kind.box", "The box of four bolts");
        EN.put("kind.chute", "The coin chute");
        EN.put("kind.draughts", "Draughts");
        EN.put("kind.dominoes", "Dominoes");
        EN.put("kind.chess", "Chess");
        EN.put("list.games", "Games");
        EN.put("games.head", "Home||Games:");
        EN.put("encore.again", "MORE");
        EN.put("encore.home", "ENOUGH");
        EN.put("report.chute", "The coin chute||The token is in the counter.||Touches: {n}. It could be done in {time}.|Time: {clock}||Touch to go on");
        EN.put("report.chute.clean", "The coin chute||The token is in the counter.||Touches: {n}. None fewer.|Time: {clock}||Touch to go on");
        EN.put("report.box", "The box of four bolts||The lid is open.||Moves: {n}. It could be done in {time}.|Time: {clock}||Touch to go on");
        EN.put("report.box.clean", "The box of four bolts||The lid is open.||Moves: {n}. None fewer.|Time: {clock}||Touch to go on");
        EN.put("kind.drivetest", "Night motocross");
        EN.put("kind.walk", "A walk");
        EN.put("jump.head", "Portal||Where to?");
        EN.put("jump.0", "LAB inc.'s hall");
        EN.put("jump.1", "The archive's far office");
        EN.put("jump.2", "Home");
        EN.put("jump.3", "The quay");
        EN.put("jump.4", "The footbridge");
        EN.put("jump.5", "The mine");
        EN.put("jump.6", "Town hall, upper floor");
        EN.put("jump.7", "The museum, inside");
        EN.put("herd.again", "The island||The island has not forgotten you.|The hot heads are back in town.|From the start.");
        EN.put("kind.flight", "Free flight");
        EN.put("drivetest.back", "TO THE SCOOTER");
        EN.put("drivetest.done", "Moto club||Night motocross: {time}.|The club leaves you the scooter:|it is in the garage.");
        EN.put("drivetest.brief", "Home||The brums\u2019 moto club is holding|night races, and calls for you.||The pickup is in the garage.|Drive to the village: the club\u2019s|scooter waits there.");
        EN.put("story.20", "#Night motocross|=What happened|The brums\u2019 moto club is holding night races and calls for Freedie."
                + "|=The job|The pickup is in the garage. Drive to the village: the club\u2019s scooter waits there. On it, to the moto club, to the start."
                + "||A race on the club\u2019s track, with the club\u2019s riders: laps and a loop, then the finish. The word at the top says where next."
                + "||After the finish, the night motocross: up the hills, over the ridge, through the wood and over the canal, to the round building, onto its roof, the jump, and into the garage.");
        EN.put("story.20.then", "=Now|The club\u2019s scooter is yours. It is in the garage.");
        EN.put("drivetest.place.1", "FIRST");
        EN.put("drivetest.place.2", "SECOND");
        EN.put("drivetest.place.3", "THIRD");
        EN.put("drivetest.leg.0", "TO THE VILLAGE");
        EN.put("drivetest.leg.1", "TO THE MOTO CLUB");
        EN.put("drivetest.leg.2", "TO THE START");
        EN.put("drivetest.leg.3", "LAP");
        EN.put("drivetest.leg.4", "THE LOOP");
        EN.put("drivetest.leg.5", "LAP");
        EN.put("drivetest.leg.6", "LAP");
        EN.put("drivetest.leg.7", "LAP");
        EN.put("drivetest.leg.8", "FINISH");
        EN.put("drivetest.leg.9", "TO THE HILLS");
        EN.put("drivetest.leg.10", "OVER THE RIDGE");
        EN.put("drivetest.leg.11", "THROUGH THE GROVE");
        EN.put("drivetest.leg.12", "OVER THE CANAL");
        EN.put("drivetest.leg.13", "TO THE ROUND HOUSE");
        EN.put("drivetest.leg.14", "ONTO THE ROOF");
        EN.put("drivetest.leg.15", "THE LEAP");
        EN.put("drivetest.leg.16", "INTO THE GARAGE");
        EN.put("report.crates", "The factory's stock||The way to the door is clear.||Moves: {n}. It could be done in {time}.||Touch to go on");
        EN.put("report.crates.clean", "The factory's stock||The way to the door is clear.||Moves: {n}. None could do it in fewer.||Touch to go on");
        EN.put("kind.8", "Documents to the archive");
        EN.put("brief.archive", "{kind}||A call from the town hall.|The town hall is north of home,|on the main street.||At the secretariat take the folder|for the archive.|Then up in the lift to the roof:|a helicopter is waiting.||Touch to go");
        EN.put("report.archive", "{kind}||The folder is in the archive.|The helicopter stands in its garden|on a broken skid.||Time: {time}||Touch to go on");
        EN.put("goal.townhall", "TOWN HALL");
        EN.put("goal.desk", "SECRETARIAT");
        EN.put("archive.hand", "Papers for the archive.|Carefully. The helicopter|is waiting on the roof.");
        EN.put("goal.lift", "TO THE LIFT");
        EN.put("goal.copter", "TO THE HELICOPTER");
        EN.put("goal.seat", "TAKE A SEAT");
        EN.put("goal.archive", "ARCHIVE");
        EN.put("goal.duty", "DUTY DESK");
        EN.put("goal.light", "LIGHTS");
        EN.put("goal.near", "BACK UP TO IT");
        EN.put("goal.tying", "THE BRUM TIES THE ROPE");
        EN.put("fault.plate", "LIGHTS");
        EN.put("fault.works", "WORKING");
        EN.put("fault.fill", "WIRES THROUGH EVERY SOCKET");
        EN.put("story.8", "#Documents to the archive|=What happened|The town hall stands on the main street, north of home: pale stone, a clock over the door, a flag on the roof. The town's archive is far off, in the north-east, at the very end of the town: a low grey house with a garden behind it.||The secretariat has made up a folder of documents, and the archive wants it today. Across the whole town is a long drive, so the town's helicopter waits on the town hall's roof. Its pilot is a brum of black brick.|=The job|Go into the town hall by its middle door. The hall is busy. The secretariat is on the left, through a door in a gilt frame: just inside it is a clerk's table, a red folder lying on it. Go up to it and take the folder.||Across the hall to the lift, on the right. Go up to the roof and get into the helicopter beside the pilot; he does the rest: in an arc over the town, across the whole of it.||Behind the archive is a garden, and in the garden a round pad. When you are down, take the folder to the archive's back door.");
        EN.put("story.8.then", "=Now|The archive's door on the garden is open. David, the clerk on duty, keeps a board on his counter: play him at draughts. They are on the list at home too, no way to go.");
        EN.put("kind.9", "Skid");
        EN.put("brief.mend", "{kind}||Nothing takes off on one skid.||There is a pickup by the archive.|At the brums' workshop take|a new skid.|Bring it and put it on.||Then take the controls:|the helicopter goes|to the town hall's roof.||Touch to begin");
        EN.put("report.mend", "{kind}||The helicopter is on the town hall's roof.|It is yours now.||Time: {time}||Touch to go on");
        EN.put("goal.skid", "SKID IN THE BED");
        EN.put("goal.mending", "MENDING");
        EN.put("goal.controls", "TAKE THE CONTROLS");
        EN.put("story.9", "#Skid|=What happened|The helicopter came down in the archive's garden and its right skid gave way.||There is a new skid at the brums' workshop, by the road out of town.|=The job|A pickup stands at the curb by the archive. Drive it to the workshop and stop on the yellow lines before its gate: the skid is put in the bed.||Drive back to the archive and get out by the pickup. You carry the skid yourself. Come to the helicopter's right side, to its door, and put it on.||Then take the controls.");
        EN.put("story.9.then", "=Now|The helicopter is yours: come to its door whenever you like and get in. It comes down anywhere level, the street or a roof. Not on the water.");
        EN.put("kind.10", "Containers");
        EN.put("brief.port", "{kind}||In the port, by the store,|the containers stand anyhow.||Climb up to the crane|and sort them by colour.||Touch to begin");
        EN.put("report.port", "{kind}||The containers are in their places.||Time: {time}||Touch to go on");
        EN.put("goal.crane", "TO THE CRANE");
        EN.put("crane.done", "DONE");
        EN.put("story.10", "#Containers|=What happened|A ship was unloaded in the port, by the store, and the containers were put down anyhow: every colour mixed in the stacks.|=The job|The port is on the waterfront, past the store. The yard with the containers is behind a fence, the crane over it. By the fence stands a tower with a ladder: climb it and you are in the cabin.||Sort the containers so that every stack is four of one colour.|=How to play|Touch a stack and the crane takes its top container. Touch another and it puts it there. It goes on an empty bay or on a container of its own colour, no more than four high.||The arrow left takes a move back. The arrow down gets you out of the cabin. Once all is in place, the box with the arrow brings new ones, one colour more.");
        EN.put("story.10.then", "=Now|The containers are in the list at home: straight into the cabin, no way to go. Or come to the port and climb the crane whenever you like.");
        EN.put("kind.11", "Navigator");
        EN.put("brief.lab", "{kind}||LAB Inc. up on the mountain|is trying out navigators for pickups.|One more tester is wanted.||Drive up to the laboratory;|they give out the device inside.||Touch to begin");
        EN.put("report.lab", "{kind}||The trial is through.|The navigator stays with you.||Time: {time}||Touch to go on");
        EN.put("goal.lab", "LAB INC.");
        EN.put("lab.parking", "PARKING");
        EN.put("lab.counter", "COUNTER");
        EN.put("lab.car", "PICKUP");
        EN.put("lab.leave", "Leave the pickup here|and go in at LAB Inc.");
        EN.put("lab.carry", "The navigator is in the box.|Take it to the pickup.");
        EN.put("lab.fit", "LAB Inc.: the device is in.|Five minutes along the line,|and it is yours.");
        EN.put("nav.quarry", "QUARRY");
        EN.put("nav.clinic", "VET CLINIC");
        EN.put("nav.concert", "CONCERT HALL");
        EN.put("nav.oldtown", "OLD TOWN");
        EN.put("nav.archive", "ARCHIVE");
        EN.put("nav.townhall", "TOWN HALL");
        EN.put("nav.workshop", "WORKSHOP");
        EN.put("nav.factory", "FACTORY");
        EN.put("story.11", "#Navigator|=What happened|Up on the mountain north-west of the town stands LAB Inc. They have made a navigator for pickups: a map in the corner of the screen, a line on it the way to go. Brums are already driving round the town trying it out.|=The job|Drive up to the laboratory. The pickup is by the house. From the town's last street, under the arch, the road goes round the mountain, twice round. At the top there is a car park: leave the pickup in a free space and go in at the tower's door. At the counter in the lobby they give you a box with the navigator in it. Take it to the pickup and unpack it: the navigator goes in by the wheel and comes on.||Then two and a half minutes along the line. Place after place: the quarry, the vet clinic, the concert hall, the old town and on. The time on the board runs only while you drive along the line toward the place; stopped, or off the line, it waits.|=The navigator|The blue line is the way. Under the map, the next turn and how far. Off the line, it flashes and finds a new way. An arrow down: turn round. Orange dots: the other testers.||Touch the map to fold it to a square; touch again to open it.");
        EN.put("story.11.then", "=Now|The navigator is yours: on foot, in the pickup, in the helicopter.");
        EN.put("kind.12", "Hotheads");
        EN.put("brief.herd", "{kind}||At night LAB Inc. tried its collider.|A black hole was born; its beam burnt|the firmware of the night shift of brums.||Morning. Fifteen brums in the town,|by threes. They follow the brum|that works: you. Once one touches you,|it goes off.||Gather all five|and lead them to the island.||Touch to begin");
        EN.put("herd.first", "{kind}||The first knot is after you.|Keep going.||The next is where|the navigator's line leads.||Touch to go on");
        EN.put("herd.came", "One more knot. {knots} of 5 after you.");
        EN.put("herd.lost", "A knot fell behind and went back.|{knots} of 5 after you.");
        EN.put("herd.all", "{kind}||All five knots are after you.||Lead them out of the town:|to the beach, along the spit|to the island, to the pier.||Touch to go on");
        EN.put("herd.blast", "{kind}||A brum caught you and went off.||Replay from the last knot.||Touch to go on");
        EN.put("herd.pier", "PIER");
        EN.put("herd.yacht", "{kind}||All fifteen are on the island.||A yacht is at the pier.|Go aboard and leave by sea.||Touch to go on");
        EN.put("herd.wreck", "{kind}||The yachts are gone.|No way off by sea.||New plan: up to the lighthouse.||Touch to go on");
        EN.put("herd.again", "{kind}||A brum caught you and went off.||Replay from the pier.||Touch to go on");
        EN.put("herd.boat", "YACHT");
        EN.put("herd.light", "LIGHTHOUSE");
        EN.put("herd.tower", "{kind}||You are on the lighthouse.|They will not come up:|the fallback only walks.||Look at the town. Over the door of home,|the secret balcony. From here you can|reach it: leap off the gallery and glide.||Behind the balcony, the study;|in it a switch.|It raises the bridge in the spit|and shuts the island.||Touch to go on");
        EN.put("herd.balcony", "BALCONY");
        EN.put("herd.lever", "SWITCH");
        EN.put("herd.park", "PARK");
        EN.put("report.herd", "{kind}||The bridge is up. The island is shut.|Fifteen brums wait there to be mended.||Time: {time}||Touch to go on");
        EN.put("pic.1", "A fake plate overheated. The brum runs|the streets and cannot stop.||Touch to go on");
        EN.put("pic.2", "Wind tore a folder out of the helicopter.|It lies on a roof among the chimneys.||Touch to go on");
        EN.put("pic.3", "The factory by the sea makes glass|for the town's street lamps.||Touch to go on");
        EN.put("pic.4", "After the rains the slope came down.|The road over the pass is blocked.||Touch to go on");
        EN.put("pic.5", "A puppy was carried out to sea.|People on the beach can't reach it.||Touch to go on");
        EN.put("pic.6", "A brum's pickup is stuck in the mud|at the bottom of the old quarry.||Touch to go on");
        EN.put("pic.7", "The concert hall is full,|and the lights did not come on.||Touch to go on");
        EN.put("pic.8", "A helicopter waits on the town hall.|The archive wants the folder today.||Touch to go on");
        EN.put("pic.9", "In the archive's garden the helicopter|landed hard: a leg of its gear broke.||Touch to go on");
        EN.put("pic.10", "A ship was unloaded in the port.|The containers stand anyhow.||Touch to go on");
        EN.put("pic.11", "Up the mountain, LAB Inc. has made|a navigator for pickups.||Touch to go on");
        EN.put("pic.14", "A traffic light broke:|it blinks yellow on every post.||Touch to go on");
        EN.put("pic.lab.night", "Night. Up the mountain, at LAB Inc.,|they are trying the collider.||Touch to go on");
        EN.put("pic.lab.blast", "In the chamber a black hole was born.|Its beam swept the brums' night shift.||Touch to go on");
        EN.put("pic.lab.morning", "Morning. Fifteen brums, on fire,|stand about the town by threes.||Touch to go on");
        EN.put("herd.jump", "Leap off the gallery and glide|to the secret balcony over home's door.");
        EN.put("story.12", "#Hotheads|=What happened|At night up on the mountain LAB Inc. was trying its collider. In the chamber a black hole was born, the size of a cherry; from its pole a thin violet beam struck, straight through the night shift of brums on their chargers. Their firmware burnt out: fifteen brums burning like fire, ticking in their chests. Of all their programs one was left, a fallback: follow the nearest brum that works.||In the morning they came down into the town and stood by threes where they were once set up. One took a golden mallet from the workshop.||The one brum in the town that works is Freedie. Once they see Freedie, they come after, the same way Freedie went. Once one touches Freedie, its burnt firmware gives way and it goes off. They can be mended only at LAB, once the hole is tamed. Till then: lead them where nobody is, to the island.|=The job|The knots in the streets are marked by orange balls; past the frame's edge, a ball shows where a knot is. Go up to each so that it sees you and follows. A knot counts once it is after you. Then lead them all out of the town: to the beach, along the spit to the island, to the pier.||Keep going: the brums run a little slower than Freedie. Left behind, they catch up: a knot after you cannot be shaken off, on foot or in a pickup. They come to the end, to the island or a blast. The navigator shows a way, but you may leave its line.||Caught: a blast, and a replay from the last knot.|=On the island|The brums follow you there too. Caught once past the pier: a replay from the pier. The lighthouse is a refuge: they will not go in. The tunnel is dark: the torch comes on by itself. Past the tunnel keep to the path: only on or back, up to the lighthouse's door. At the door Freedie runs in without a touch and comes out on the gallery at the top: arrows in the air show where to leap.||The fallback only walks: up ladders, over roofs, into houses and lifts the brums do not go; they wait below, at the door.|=The navigator|The line on the map leads to the nearest knot not yet after you: along the streets, turn after turn. Under the map, the next turn and how far. Orange dots: the brums after you.||The map folded to a square: touch it to open it.|=The board|Top right: the time, and how many brums are after you.");
        EN.put("kind.13", "Black Cherry");
        EN.put("kind.14", "Traffic Lights");
        EN.put("kind.17", "The Museum");
        EN.put("brief.museum", "{kind}||In the night brums went off|not only by the sea: one of them|at the museum\u2019s door.|The way in is blocked, and|the hall is smouldering.||Drive west, over the canal.|A lift in the block north of|the museum goes up to the roofs.|Jump over onto the museum\u2019s roof,|then down onto the balcony.||Touch to begin");
        EN.put("museum.door", "{kind}||Leave the door shut!||The hall smoulders behind it.|Open it, and the air rushes in|and it all goes up at once.||The Portal goes past every door,|right into the hall. It is in|the old house on the seafront:|through the flat downstairs,|up the winding stair.||Touch to go on");
        EN.put("museum.hall", "{kind}||The floor smoulders here and there.|It glows, or it hides under ash.||The watch shows the heat all round:|the top of its ring is ahead.|Keep off where the ring is red.||Take the painting down|from the far wall.||Touch to go on");
        EN.put("museum.hot", "{kind}||Too hot.||Once more from the Portal\u2019s cube.|Watch the ring and go round|where it is red.||Touch to go on");
        EN.put("report.museum", "{kind}||The painting is off its wall|and out of the heat.||Time: {time}||Touch to go on");
        EN.put("story.17", "#The Museum|=What happened|The night the hot heads came down from the mountain, brums went off in other parts of the town as well. There are craters along the streets, and one of them is at the museum\u2019s door: the stone front came down over the steps, and the blast blew the lantern off the blue dome.||Nothing burns in the open. The hall smoulders: hot, full of smoke, and short of air."
                + "|=The job|The museum stands at the west end of the town, under the cable way. The smoke shows it from far off.||The door is blocked. In the block north of the museum a lift goes up to the roof: its door is on the far street. Up there, cross the block over its roofs, by the ladders between them, to the high roof on the museum\u2019s side.||From its edge, jump and glide over the street onto the museum\u2019s roof. The balcony is on the side of the square, below the long roof: step off the edge right over it.||Down in the street again, take the lift once more."
                + "|=The Portal|The balcony\u2019s door must stay shut: it would let the air in. The Portal needs no door. It is in the old house on the seafront, where the green brum reads on the sofa. Past the shelf of books a winding stair goes up to the hall with the golden mallet, and there, through the white door, is the Portal. On its list the museum comes first."
                + "|=The hall|The floor smoulders in places. Some of them glow; others lie under ash and show only from close to. The watch on the hand feels them all: the ring round its face is the heat round about, its top the way ahead. The face fills up as Freedie gets hotter, and cools down clear of the heat.||The painting hangs on the far wall, in the middle arch.");
        EN.put("goal.museum.up", "UP TO THE ROOFS");
        EN.put("goal.museum.roof", "TO THE MUSEUM");
        EN.put("goal.museum.balcony", "TO THE BALCONY");
        EN.put("goal.museum.house", "TO THE OLD HOUSE");
        EN.put("goal.museum.stair", "UP THE STAIR");
        EN.put("goal.museum.portal", "TO THE PORTAL");
        EN.put("goal.museum.painting", "TO THE PAINTING");
        EN.put("now.17.goal.museum.house", "The old house stands on the seafront. In at its door, to the flat where the green brum reads.");
        EN.put("now.17.goal.museum.stair", "The winding stair is in the corner, past the shelf of books. It goes up to the hall with the golden mallet.");
        EN.put("now.17.goal.museum.portal", "The white door at the end of the hall, then along the corridor to the red circle. Pick the museum.");
        EN.put("now.17.goal.museum.painting", "It hangs on the far wall, in the middle arch. The ring round the watch shows the heat round about, its top the way ahead: go where it is not red.");
        EN.put("now.17.goal.museum.up", "The museum\u2019s door is blocked. The lift is in the block north of the museum, its door on the far street.");
        EN.put("now.17.goal.museum.roof", "Over the roofs, by the ladders, to the high roof on the museum\u2019s side. From its edge jump toward the dome and glide.");
        EN.put("now.17.goal.museum.balcony", "The balcony is on the side of the square, under the edge of the long roof. Step off right over it.");
        EN.put("kind.16", "The rink");
        EN.put("brief.rink", "{kind}||A call from the covered rink:|two blocks east of home,|past the taxi stand.||The club is training|and is a player short.||Go in at the glass doors|and out onto the ice.||Touch to begin");
        EN.put("report.rink", "{kind}||The game is won.|The club asks you back.||Time: {time}||Touch to go on");
        EN.put("report.rink.lost", "{kind}||The game is played.|The club asks you back.||Time: {time}||Touch to go on");
        EN.put("story.16", "#The rink|=What happened|Two blocks east of home, past the taxi stand, a covered rink takes up a whole block: a low grey hall under a steel roof, a puck and two crossed mallets over the doors.||Brums play their own game there. The ice is marked out like a table, each player has a mallet with its head down on the ice, and there is one big puck. The club trains in the mornings, and today it is a player short.|=The job|Go in at the glass doors. Onto the ice through the gate in the near boards, right of the goal.||On the ice Freedie follows your finger. Keep the finger anywhere on the screen: Freedie keeps a distance from it, so you see the stroke. Freedie never leaves that half of the rink.||Against Freedie is a black brum of the club. He is a little slower and sees the puck a little late. The puck bounces off the boards; a goal is when it goes into the net. First to seven. One game, whoever wins it: played, and the job is done. The key at the bottom left leaves the ice.");
        EN.put("darts.her", "FREEDIE");
        EN.put("darts.anna", "ANNA");
        EN.put("darts.trial", "PRACTICE");
        EN.put("darts.what", "MISS|OUT|0|ROBIN HOOD|BULL|TREBLE|DOUBLE");
        EN.put("darts.how", "Flick a finger up: the throw.|Sharper: higher. Softer: lower.");
        EN.put("darts.won", "FREEDIE WINS");
        EN.put("darts.lost", "ANNA WINS");
        EN.put("darts.drawn", "A DRAW");
        EN.put("draughts.his", "DAVID");
        EN.put("draughts.how", "Touch a man, then a square.|To take is a must, backward too.|A king goes the whole board across.");
        EN.put("draughts.must", "To take is a must.");
        EN.put("draughts.sure", "Give the game up? Touch again.");
        EN.put("report.draughts.won", "Draughts||Freedie wins.||Moves: {n}.||Touch to go on");
        EN.put("report.draughts.lost", "Draughts||David wins.||Moves: {n}.||Touch to go on");
        EN.put("report.draughts.drawn", "Draughts||A draw.||Moves: {n}.||Touch to go on");
        EN.put("dominoes.sofia", "SOFIA");
        EN.put("dominoes.ask", "A game of dominoes?|The table is upstairs.");
        EN.put("dominoes.stock", "STOCK");
        EN.put("dominoes.how", "Touch a bone:|a number to the same number.");
        EN.put("dominoes.which", "To which end?|Touch a light.");
        EN.put("dominoes.wrong", "It fits neither end.");
        EN.put("dominoes.can", "One of yours goes.");
        EN.put("dominoes.draw", "None of yours goes.|Take one from the stock.");
        EN.put("dominoes.pass", "Nothing goes, no stock.|The turn is passed.");
        EN.put("dominoes.fish", "Blocked: nothing goes.|Fewer points in hand win.");
        EN.put("report.dominoes.won", "Dominoes||Freedie wins.||Points in hand|Freedie: {n}, Sofia: {time}||Touch to go on");
        EN.put("report.dominoes.lost", "Dominoes||Sofia wins.||Points in hand|Freedie: {n}, Sofia: {time}||Touch to go on");
        EN.put("report.dominoes.drawn", "Dominoes||A draw.||Points in hand|Freedie: {n}, Sofia: {time}||Touch to go on");
        EN.put("chess.jose", "JOSE");
        EN.put("chess.how", "Touch a man, then a square.");
        EN.put("chess.check", "Check.");
        EN.put("chess.mate", "Mate.");
        EN.put("chess.stale", "Stalemate: no moves.");
        EN.put("chess.draw", "A draw.");
        EN.put("chess.up", "The game is given up.");
        EN.put("chess.choose", "A pawn at the board\u2019s end.|Touch what it is to be.");
        EN.put("mates.number", "PROBLEM {n}");
        EN.put("mates.1", "White to mate|in one move.");
        EN.put("mates.2", "White to mate|in two moves.");
        EN.put("mates.3", "White to mate|in three moves.");
        EN.put("mates.wrong", "No mate that way.|The move is taken back.");
        EN.put("report.mates.won", "Chess||Mate. The problem is solved.||Problem {n} of {time}.||Touch to go on");
        EN.put("report.chess.won", "Chess||Freedie wins.||Moves: {n}.||Touch to go on");
        EN.put("report.chess.lost", "Chess||Jose wins.||Moves: {n}.||Touch to go on");
        EN.put("report.chess.drawn", "Chess||A draw.||Moves: {n}.||Touch to go on");
        EN.put("goal.rink", "THE RINK");
        EN.put("goal.rink.ice", "ONTO THE ICE");
        EN.put("now.goal.rink", "The rink is two blocks east of home, past the taxi stand. Glass doors in the middle of its south side.");
        EN.put("now.goal.rink.ice", "Onto the ice through the gate in the near boards, right of the goal. Step onto the ice and the game begins.");
        EN.put("kind.hockey", "A game on the rink");
        EN.put("kind.15", "Arcade");
        EN.put("brief.arcade", "{kind}||Deep in the night. In the stacks,|under the tallest tower, there is|an arcade. It is open till morning.||One machine has gone dark:|its screen hisses in grey bands.||Open its back cover|and mend it.||Touch to begin");
        EN.put("report.arcade", "{kind}||The machine works again.||Time: {time}||Touch to go on");
        EN.put("story.15", "#Arcade|=What happened|In the stacks, in the podium under the tallest tower, there is an arcade. It is open all night: neon under the ceiling, a carpet the colour of the night, rows of machines, each playing its own game by itself while nobody plays.||Tonight one of the machines went dark. Its screen shows nothing but hissing grey bands.|=The job|Get to the arcade: glass doors in the middle of the podium's south side, a little invader lit over them.||The broken machine stands in the middle of the hall, its screen to the doors. Go round it and stand behind it: the back cover will open. Inside is the coin chute, a token stuck in it. Turn the washers with a touch till their grooves make one way from the slot to the counter. Gear washers mesh: turn one, and the next turns the other way.");
        EN.put("goal.arcade", "THE ARCADE");
        EN.put("goal.arcade.back", "THE BACK COVER");
        EN.put("now.goal.arcade", "The arcade is under the tallest tower of the stacks, in the middle of the podium's south side. Go in at the glass doors.");
        EN.put("now.goal.arcade.back", "The broken machine stands in the middle of the hall, its screen to the doors. Go round it and stand behind it: the cover will open.");
        EN.put("goal.chute", "TOKEN");
        EN.put("chute.plate", "COIN CHUTE");
        EN.put("chute.how", "TOUCH A WASHER: IT TURNS.|GEARS TURN THEIR NEIGHBOUR BACK.");
        EN.put("now.goal.chute", "A token has stuck in the coin chute, and the machine will not come on. Under the slot, twelve washers with grooves. Touch a washer: it turns a quarter of the clock's way. Gear washers mesh: the next one turns the other way. Line the grooves up into one way from the slot to the counter, and the token rolls down. The way already open is lit. It can be gone past: the button high on the right.");
        EN.put("goal.arcade.button", "THE BUTTON");
        EN.put("now.goal.arcade.button", "The machine is on. Try it: stand in front of it, and Freedie strikes its button with the mallet and it shows its menu. The first level is enough.");
        EN.put("machine.menu.0", "NAME: FREEDIE");
        EN.put("machine.menu.1", "HUMAN");
        EN.put("machine.menu.2", "BRUM");
        EN.put("machine.menu.3", "START GAME?");
        EN.put("machine.done", "JOB DONE. HOME");
        EN.put("brief.fault", "{kind}||The brum from the quarry asks you|to take his job: his pickup is in|for mending, and in the town|a set of lights has gone wrong,|blinking amber on every post.||Find the crossing. On a post there|is a grey box. Go up to it: it opens.|Join the wires.||Touch to go");
        EN.put("report.fault", "{kind}||The lights work again.|The brum says thank you.||Time: {time}||Touch to go on");
        EN.put("story.14", "#Traffic Lights|=What happened|The brum Freedie pulled out of the quarry was on his way to a job: a set of lights in the town has gone wrong. His pickup is in the workshop now, and he asks Freedie to take the job on.||Lights gone wrong blink amber on every post at once. The cars go through the crossing slowly, and people cross as at a zebra with no lights.|=The job|Find the crossing: the mark shows it. On the post on the right of the cars going north there is a grey box.||Go right up to the box and stand there: it opens. Inside are the wires of the three lamps, red, amber and green. Join each pair of ends with a wire of its colour, drawing it with your finger from socket to socket. No two wires cross. Once all three pairs are joined, the plate says it works.");
        EN.put("brief.cherry", "{kind}||LAB Inc. needs help. The black hole|is still in its trap, but the collider's|ring is out of true: the hole spins,|its beam sweeps the hall.||Take the lift down from the LAB lobby|to the collider hall. Knock the loose|magnets back with the mallet.|Keep out of the beam.||Touch to go");
        EN.put("cherry.hall", "{kind}||The collider hall.||The detector's plate is overheated|and fires particles back.|Strike them back with the mallet \u2014|every hit cools it.||Touch to go on");
        EN.put("cherry.word.0", "BLACK HOLE");
        EN.put("cherry.word.1", "CLOUD CHAMBER");
        EN.put("cherry.word.2", "NUCLEUS");
        EN.put("cherry.round.1", "The round is yours. Two magnets set.|Now the magnetic field.");
        EN.put("cherry.round.2", "The round is yours. Two more magnets.|The last one: the nucleus.");
        EN.put("cherry.overheat", "The plate overheated \u2014|the round again.");
        EN.put("cherry.set", "Magnet in place. Left: {left}");
        EN.put("cherry.burn", "The beam! Firmware heating: {p}%");
        EN.put("cherry.hot", "{kind}||The beam burnt your firmware.|Overheated.||Replay from the lift.|The magnets set stay set.||Touch to go on");
        EN.put("cherry.lift", "LIFT");
        EN.put("cherry.magnet", "MAGNET");
        EN.put("report.cherry", "{kind}||The ring holds the hole. The beam is out.||The brums on the island are on their way|to LAB, to the chargers. The bridge|on the spit is down, the island open.||Time: {time}||Touch to go on");
        EN.put("story.13", "#Black Cherry|=What happened|After that night the black hole stayed in its trap over the detector, the size of a cherry. The ring of magnets that keeps it quiet is out of true: six magnets were knocked off their stands. And the detector's plate has overheated and fires back what flies into it: high-energy particles, each as big as a tangerine.||LAB's brums cannot go down there: the particles burn firmware. Freedie is tougher, and the mallet is always at hand.|=The job|Go up to LAB Inc. on the mountain. In the lobby, the lift down to the collider hall. Strike the particles back into the plate with the mallet, as with a racket (touch the screen when one is near). Every hit cools the plate; every one that gets past you heats it. Cool it to zero and the round is yours, and two magnets go back in place.|=Three rounds|Each time something of its own stands between you and the plate. The black hole: it pulls the particles, harder the closer they pass; what falls past its horizon is gone. The cloud chamber: the magnetic field turns the red ones one way and the blue the other. The nucleus: it pushes them away; one flying straight at it may be thrown back.");
        EN.put("report.panel", "Panel||The panel is put right.||Time: {time}||Touch to go on");
        EN.put("panel.plate", "LIGHTING");
        EN.put("brief.concert", "{kind}||A technical call:|the concert hall,|north of the old town.|The hall is full, and there is no light:|not one lamp burns.||The panel is in the wings.|Mend its wiring, throw the switch.|Then take your chair.||Touch to go");
        EN.put("report.concert", "{kind}||Morning.|Last night the hall had its lights,|and the concert went ahead.||Time: {time}||Touch to go on");
        EN.put("story.7", "#Lights in the hall|=What happened|The concert hall stands north of the old town.||Tonight the hall is full, and the lights have not come on: not one lamp burns. The people sit in the dark, the pianist waits at the piano. The keeper has called Freedie: in the panel in the wings the wiring has come apart.||=The job|Get to the concert hall and go in by the middle doors. The door to the wings is on the right, by the stage.||In the dark the torch comes on by itself. Its light goes where you look.||In the panel the wires run through squares. Touch a square, and it turns. The power comes from the feed in the middle; what it reaches glows. The three lamps are not all of it: the lights come on when the power reaches every square. Then no wire points into the frame or into nothing. While the lamps burn and the panel is not yet whole, the dead squares blink.||Then the switch goes green. Throw it.||With the lights on, go to your chair: in the back row, at its end by the left wall, and made to your size. Sit down, and the pianist begins.");
        EN.put("kind.6", "Tow");
        EN.put("goal.quarry", "QUARRY");
        EN.put("goal.workshop", "WORKSHOP");
        EN.put("brief.tow", "{kind}||Past the pass, east of the road|to the village, a brum's pickup|has gone down into the quarry|and cannot get out."
                + "||Back up to it,|bumper to bumper:|he ties the rope himself.|Tow it to the brums' workshop|by the town's last street,|by the road out.||Touch to go");
        EN.put("report.tow", "{kind}||The pickup is at the workshop,|being mended.|The brum is left without wheels.||Time: {time}||Touch to go on");
        EN.put("story.6", "#A pickup in the quarry|=What happened|Past the pass, in the fields east of the road to the village, there is the quarry: a long hill opened up from inside. Gravel on its floor, five benches round it, a haul road winding up them for the trucks; an excavator, a bulldozer, a loader and a crusher at work. A brum from the workshop drove out there for stone, went down to the floor nose first, up to the rock face, and the pickup sank in the mud to its axles.||It cannot get out by itself: the wheels only dig deeper. There is no one else to call, so the service calls Freedie.||The brums' workshop is at the town's last street, by the road out: a dark brick house, two gates and a turquoise plate over them. Brums are put together there, and their things mended.||=The job|The quarry is past the pass, east of the road to the village, in the fields. The way in is a cut in the hill's west side, from the road. If you are not at the pass, take a duty pickup and drive north, out of town and through the pass.||Drive up to the brum's pickup and stop with your back to his, a few meters at most. The rope goes from back bumper to back bumper: his pickup faces the rock and can only come out backward, while yours pulls going forward. The brum gets out, takes the rope from his own bed, ties it to his pickup and to yours and gets back behind his wheel. Touch the screen not to wait.||Now drive: the brum's pickup follows on the rope. Bring it to the workshop and stop in the yellow bay on the road before the gates.");
        EN.put("kind.5", "Puppy at sea");
        EN.put("goal.puppy", "PUPPY");
        EN.put("goal.clinic", "VETS'");
        EN.put("brief.puppy", "{kind}||A call from the beach east of home,|past the warehouse: a puppy at sea,|with no strength to swim back.|People are gathered at the water.||Take a duty pickup.|Swim out to the puppy|and take it to the vets':|three streets up from the sea,|a block east of home.||Touch to go");
        EN.put("brief.puppy.again", "{kind}||Replay job.||The puppy at sea, east of home.|Swim out, take it to the vets'.||Touch to go");
        EN.put("report.puppy", "{kind}||The puppy is at the vets'.|Wet, but whole.||Time: {time}||Touch to go on");
        EN.put("story.5", "#A puppy at sea|=What happened|On the beach east of home, past the warehouse, people saw a puppy in the water. It was carried out from the shore, and it can no longer swim back: it keeps afloat, but cannot make the shore.||People gathered at the water's edge. Someone called the town service. The service calls Freedie: a brum is heavier than water, but swims, and a cold sea is nothing to brums.||The vets' is three streets up from the sea, a block east of home: a white house with a turquoise band and a paw over the door.||=The job|Take a duty pickup and drive east along the shore road.||Down from the promenade to the beach by the steps, or with a jump. Into the water: where it is deep, Freedie swims. Hold a finger: the swim goes the way you look. Swim right up to the puppy, and Freedie takes it.||Back to the shore, to the pickup, and take the puppy to the vets': stop in the yellow bay before the door. Freedie carries it in without a touch.");
        EN.put("story.1", "#Burning plates|=What happened|Every brum has a plate on the brow. It holds the stone together as one body and lets it move. The true plates are made by the town workshop: each has a number, and lasts longer than a house stands.||Forgeries are cast somewhere in cellars. They are cheaper, and at first they work as well. Then they overheat. A brum with a burning plate does not hear the street: it runs blind and cannot stop by itself.||Knocking the plate off is the one way to stop it without real harm: without its plate the brum falls apart, but the stones are whole. They are gathered and taken to the workshop, where the brum is put together again and given a true plate. Where the forgeries come from, the service does not know yet.||=The job|Three to seven brums, and as long as it takes to run round them all. Catch each one and knock its plate off with the mallet: touch the screen while a runaway is ahead, and the mallet flies by itself. Run right up to one, and it flies without a touch.||Hold a finger: run. Aside: turn. Up: jump; down: slide.||A burning brum shows from afar: it glows. The top of the screen says how far the nearest one is.");
        EN.put("story.2", "#A folder on the roofs|=What happened|Over the town, the net of papers under the town hall's helicopter came loose. Nearly all of it was held; one folder fell onto the roofs and lies somewhere among the chimneys.||It holds originals for the town archive: signed contracts, sealed plans. There are no copies. Not found today, tomorrow the rain will soak it or the wind will take it.||The helicopter cannot land on the roofs and circles over the place. The call did not come to Freedie alone: three more brums are already on their way. It happens seldom, and the roofs are a good school: ladders, jumps, wind, other elbows. Brums all leave the workshop alike, the town makes them different, and each of the three wants this job to be theirs. Not enemies, rivals. But the roofs are tight, and a mallet is an argument too.||=The job|Get to the folder before the three other brums. The helicopter circles over the place, the green mark shows the way; at the top, how far the folder is.||Up a fire escape, then over the roofs. Finger up: jump; up again in the air: higher; hold it: glide. On the folder's roof its sign floats over it: touch it, and the folder is yours.||The three are violet; at the top left, how far each has still to go. A brum can be knocked down with the mallet: it falls apart and is out, and the workshop puts it together again.");
        EN.put("story.2.then", "=Now|Sofia of the town hall\u2019s secretariat plays dominoes. Go up to her little table: the game waits on the upper floor. It is on the list at home too, no way to go.");
        EN.put("story.3", "#Glass for the lamps|=What happened|The factory with the chimney, west of home, makes the glass for the street lamps. The warehouse to the east hands it out to the town's repair crews.||There are many lamps in the town, and they fall often. Some to the wind and the lorries. Some to the duty pickup that does not break.||The crates are heavy, and glass does not like to be hurried. So it goes by pickup, and is loaded by a crane from the roof: the crane's console is deep in the factory's stock, past the crates.||=The job|Take a duty pickup: stand by it a moment, and you are in. Drive to the factory and stop in the yellow bay at its gate. Get out and go in at the gate: the loading's console is deep in the stock, but the way is blocked by crates. The stock is seen from above: a crate slides only along its length, draw it with a finger. Freedie keeps to one lane. Once the way to the door is clear, Freedie is at the console. Over it, the loading's sign: touch it, and the crates come down onto the bed. Then to the warehouse, into the bay at its gate: the crates are taken off by the crane.||=The stock|High on the left, the way out and a move back; on the right, past it. Under the name: your moves, and the fewest there are. The crates stand differently each time.||At the wheel: the steering wheel under the thumb. Aside it turns, up is the throttle, down the brake; hold it down standing still, and the pickup backs. Let go, and it rolls to a stop.");
        EN.put("story.4", "#The pass|=What happened|Beyond the ridge there is a village. One road goes there.||After the rains the slope over the pass slides. Logs, stumps, stones and clay come down onto the road, and wedge fast between the rocks.||=The job|Take a duty pickup and drive north, out of town. Past the town, the pickup keeps to the road's bends by itself.||The heap stands like a wall: the pickup will not get through it, and the mallet and Freedie's own weight will not stir it. It takes a charge out of the pickup's bed.||Get out and go to the back of the bed. The charge lies in a steel box, its lid held by four bolts. Each bolt runs in its own groove; draw it with a finger. The lid opens once all four are out of the eyes at the box's edge. The bolts are in each other's way. In one square is a turntable with a slot: a bolt passes over it only along the slot; a touch turns it, if no bolt lies on it. The lid open, the charge is in Freedie's hand. Go up to the heap and stand by it a moment: the charge is set, its fuse lit. Stand clear: in a few seconds the blast throws the heap apart. Once there is a way through as wide as the pickup, the road is open.");
        EN.put("story.back", "Touch to go back");
        EN.put("pause.story", "About the job");
        EN.put("pause.skip", "Put the job by");
        EN.put("pause.leave", "Leave the replay");
        EN.put("pause.point", "From the last point");
        EN.put("trials.head", "Trials");
        EN.put("trials.note", "A sandbox: the game is left as it is");
        EN.put("trials.leave", "Leave the trial");
        EN.put("trials.shut", "Close");
        EN.put("trials.mark", "TRIAL");
        EN.put("report.leave", "{kind}||Replay left.|Everything stays as it was.||Touch to go on");
        EN.put("rescue.open", "The road is open.");
        EN.put("report.skip", "{kind}||The job is put by.|It waits on home's list,|not done.||Touch to go on");
        EN.put("list.undone", "{job} \u2014 not done");
        EN.put("best.first", "Best time.|");
        EN.put("best.new", "New record. Was: {time}|");
        EN.put("best", "Best time: {time}|");
        EN.put("pause.lang", "Language: {x}");
        EN.put("pause.sound.on", "Sound: on");
        EN.put("pause.sound.off", "Sound: off");
        EN.put("lang.system", "system");
        EN.put("pause.results", "Results");
        EN.put("results", "Results||{rows}||Touch to go back");
        EN.put("results.none", "No times yet.");
        EN.put("kind.1", "The hunt");
        EN.put("kind.2", "The folder");
        EN.put("kind.3", "The delivery");
        EN.put("kind.4", "Call out");
        EN.put("brief.rescue", "{kind}||The road to the village over the hills|is blocked in the pass:|rocks, fallen trunks."
                + "||Take a duty pickup.|The road goes north,|up the street by home and out of town."
                + "||Open a way through the pass.||Touch to go");
        EN.put("brief.rescue.again", "{kind}||Replay job.||Open a way through the pass.||Touch to go");
        EN.put("report.rescue", "{kind}||The pass is open.|The road to the village is clear.||Time: {time}"
                + "||Touch to go on");
        EN.put("goal.pass", "PASS");
        EN.put("goal.village", "VILLAGE");
        EN.put("goal.charge", "CHARGE FROM THE BED");
        EN.put("box.lid", "BOX");
        EN.put("box.open", "OPEN");
        EN.put("box.hint", "ALL FOUR BOLTS OUT OF THEIR EYES");
        EN.put("goal.heap", "THE CHARGE TO THE HEAP");
        EN.put("goal.away", "STAND CLEAR");
        EN.put("rescue.heap", "{kind}||The heap will not be driven through|or cleared by hand: it stands like a wall."
                + "||The charge is in the bed,|in a bolted box.|Open the box.||Touch to go on");
    }

    private Lang() {
    }

    /** The language by its code (two letters): its file, if the game has one; English otherwise. */
    static void use(World.Host host, String code) {
        words = EN;
        if (code == null || code.equals("en")) return;
        byte[] b = host.asset("lang/" + code + ".txt");
        if (b == null) return;
        HashMap<String, String> m = new HashMap<String, String>();
        for (String line : new String(b, StandardCharsets.UTF_8).split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int eq = line.indexOf('=');
            if (eq > 0) m.put(line.substring(0, eq).trim(), line.substring(eq + 1));
        }
        words = m;
    }

    /** A language's name in its own words (as its file gives it; English's, here). */
    static String own(World.Host host, String code) {
        if (code.equals("en")) return "English";
        byte[] b = host.asset("lang/" + code + ".txt");
        if (b != null)
            for (String line : new String(b, StandardCharsets.UTF_8).split("\n"))
                if (line.startsWith("lang.self=")) return line.substring(10).trim();
        return code;
    }

    /** Whether there are words for the key, in the language used or in English. */
    static boolean has(String key) {
        return words.containsKey(key) || EN.containsKey(key);
    }

    /** So many brums, in words: the count and the word in the form the count takes (three to seven). */
    static String brums(int count) {
        String key = count % 10 >= 2 && count % 10 <= 4 && (count % 100 < 12 || count % 100 > 14) ? "brums.few" : "brums.many";
        String s = words.get(key);
        if (s == null) s = EN.get(key);
        return s.replace("{c}", String.valueOf(count));
    }

    /** A text as its lines, with the mission's number and a time filled in. */
    static String[] lines(String key, int n, String time) {
        String s = words.get(key);
        if (s == null) s = EN.get(key);
        // what job it is by its kind, not its number: the number is the game's count, not the player's
        if (s.contains("{kind}")) s = s.replace("{kind}", lines("kind." + World.kindOf(n), 0, null)[0]);
        s = s.replace("{n}", String.valueOf(n)).replace("{time}", time == null ? "" : time);
        return s.split("\\|", -1);
    }
}
