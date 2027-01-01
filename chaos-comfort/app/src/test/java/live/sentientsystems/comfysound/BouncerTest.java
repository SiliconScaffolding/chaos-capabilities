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
        assertFalse(b.startedShouldPause(YT, 0)); b.talkingStarted(1000); b.stopped(YT, 1100); b.talkingEnded(5000);
        assertFalse(b.startedShouldPause(YT, 5200)); }
    @Test public void a_different_app_barging_in_is_paused() {
        b.startedShouldPause(BOOK, 0); b.talkingStarted(1000); b.stopped(BOOK, 1100); b.talkingEnded(5000);
        assertTrue(b.startedShouldPause(YT, 5200)); }
    @Test public void pressing_play_on_an_ordinary_day_is_never_touched() { assertFalse(b.startedShouldPause(YT, 99_999)); }
    @Test public void long_after_talking_play_is_play() { talk(0, 1000); assertFalse(b.startedShouldPause(YT, 9_001)); }
    @Test public void the_car_trying_again_at_once_is_paused_again() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT, 1310); assertTrue(b.startedShouldPause(YT, 2300)); }
    @Test public void a_person_pressing_play_after_a_catch_wins() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT, 1310); assertFalse(b.startedShouldPause(YT, 4500)); }
    @Test public void it_never_fights_forever() {
        talk(0, 1000); int n = 0;
        for (int i = 0; i < 10; i++) if (b.startedShouldPause(YT, 1300 + i * 500)) { n++; b.stopped(YT, 1310 + i * 500); }
        assertEquals(Bouncer.MAX_CATCHES, n); }
    @Test public void getting_in_the_car_starts_nothing() { b.deviceConnected(1000); assertTrue(b.startedShouldPause(YT, 6000)); }
    @Test public void talking_twice_is_caught_twice() {
        talk(0, 1000); assertTrue(b.startedShouldPause(YT, 1300)); b.stopped(YT, 1310); talk(3000, 4000); assertTrue(b.startedShouldPause(YT, 4300)); }
    @Test public void a_microphone_left_open_for_ages_does_not_block_play() { b.talkingStarted(0); assertFalse(b.startedShouldPause(YT, 61_000)); }

    // 🚗 Ren at the red light, 2026-12-31: the music was ON, a message came in, and it never came back.
    private void music(long at) { assertFalse(b.startedShouldPause(YT, at)); }
    @Test public void a_message_read_aloud_then_a_spoken_reply_then_the_music_comes_back() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_200); talk(112_000, 118_000); assertFalse(b.startedShouldPause(YT, 118_500)); }
    @Test public void it_does_not_matter_if_the_voice_starts_a_hair_before_the_music_stops() {
        music(0); b.soundStarted(99_900); b.stopped(YT, 100_000); talk(112_000, 118_000); assertFalse(b.startedShouldPause(YT, 118_500)); }
    @Test public void reply_then_a_second_microphone_to_say_send_it() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_200); talk(112_000, 118_000); talk(121_000, 122_000); assertFalse(b.startedShouldPause(YT, 122_500)); }
    @Test public void the_microphone_itself_cutting_the_music_off_first() {
        music(0); b.stopped(YT, 100_000); talk(100_700, 105_000); assertFalse(b.startedShouldPause(YT, 105_500)); }
    @Test public void a_long_call_still_gives_the_music_back() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_100); talk(110_000, 2_500_000); assertFalse(b.startedShouldPause(YT, 2_501_000)); }
    @Test public void music_i_paused_myself_stays_off_even_if_a_message_comes_later() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(130_000); talk(140_000, 145_000); assertTrue(b.startedShouldPause(YT, 145_500)); }
    @Test public void music_i_paused_after_it_came_back_stays_off() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_200); talk(112_000, 118_000); music(118_500); b.stopped(YT, 121_000);
        assertTrue(b.startedShouldPause(YT, 122_000)); }
    @Test public void an_old_interruption_is_no_excuse() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_200); talk(600_000, 601_000); assertTrue(b.startedShouldPause(YT, 601_500)); }
    @Test public void the_other_app_still_may_not_barge_in_after_a_message() {
        music(0); b.stopped(YT, 100_000); b.soundStarted(100_200); talk(112_000, 118_000); assertTrue(b.startedShouldPause(BOOK, 118_500)); }
}
