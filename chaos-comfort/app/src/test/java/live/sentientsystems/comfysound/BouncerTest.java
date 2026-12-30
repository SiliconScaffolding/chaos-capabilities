package live.sentientsystems.comfysound;

import static org.junit.Assert.*;
import org.junit.Test;

/** 🧪 "Stay off" as tests that can fail. The first two are Ren's actual bug. */
public class BouncerTest {
    private static final String YT = "youtube music", BOOK = "audible";
    private final Bouncer b = new Bouncer();
    private void talk(long from, long to) { b.talkingStarted(from); b.talkingEnded(to); }

    @Test public void quiet_then_talk_then_send_and_music_starts_itself_is_paused() { talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); }
    @Test public void the_audiobook_too() { talk(0, 1000); assertTrue(b.startedShouldPause(BOOK, 1300)); }
    @Test public void starting_while_still_talking_is_paused() { b.talkingStarted(0); assertTrue(b.startedShouldPause(YT, 500)); }
    @Test public void music_that_was_already_on_may_come_back() {
        assertFalse(b.startedShouldPause(YT, 0)); b.talkingStarted(1000); b.stopped(YT); b.talkingEnded(5000);
        assertFalse(b.startedShouldPause(YT, 5200)); }
    @Test public void a_different_app_barging_in_is_paused() {
        b.startedShouldPause(BOOK, 0); b.talkingStarted(1000); b.stopped(BOOK); b.talkingEnded(5000);
        assertTrue(b.startedShouldPause(YT, 5200)); }
    @Test public void pressing_play_on_an_ordinary_day_is_never_touched() { assertFalse(b.startedShouldPause(YT, 99_999)); }
    @Test public void long_after_talking_play_is_play() { talk(0, 1000); assertFalse(b.startedShouldPause(YT, 9_001)); }
    @Test public void the_car_trying_again_at_once_is_paused_again() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT); assertTrue(b.startedShouldPause(YT, 2300)); }
    @Test public void a_person_pressing_play_after_a_catch_wins() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT); assertFalse(b.startedShouldPause(YT, 4500)); }
    @Test public void it_never_fights_forever() {
        talk(0, 1000); int n = 0;
        for (int i = 0; i < 10; i++) if (b.startedShouldPause(YT, 1300 + i * 500)) { n++; b.stopped(YT); }
        assertEquals(Bouncer.MAX_CATCHES, n); }
    @Test public void getting_in_the_car_starts_nothing() { b.deviceConnected(1000); assertTrue(b.startedShouldPause(YT, 6000)); }
    @Test public void talking_twice_is_caught_twice() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT); talk(3000, 4000); assertTrue(b.startedShouldPause(YT, 4300)); }
    @Test public void a_microphone_left_open_for_ages_does_not_block_play() { b.talkingStarted(0); assertFalse(b.startedShouldPause(YT, 61_000)); }
}
