package app.still;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

public class PromptTest {
    private final ResponseTest.TestClock clock = new ResponseTest.TestClock();
    private final RemindersTest.Phone phone = new RemindersTest.Phone();
    private final Path files;
    private final Prompts prompts;

    private PromptTest(Path files) {
        this.files = files;
        prompts = new Prompts(files);
        new Reminders(files, clock, phone).setEnabled(true);
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        new PromptTest(root.resolve("edit")).editStartingPrompt();
        new PromptTest(root.resolve("rotate")).rotateAfterAddingPrompts();
        new PromptTest(root.resolve("moved")).avoidRepeatAfterEdits();
        new PromptTest(root.resolve("image")).keepPostedImage();
        new PromptTest(root.resolve("blank")).requirePromptText();
    }

    private Post deliver() {
        clock.now = phone.alarm;
        new Reminders(files, clock, phone).onAlarm();
        assert phone.visible().postedAt().equals(clock.now);
        return phone.visible();
    }

    private void rotateAfterAddingPrompts() {
        String first = deliver().prompt();
        assert deliver().prompt().equals(first);
        prompts.add(new Prompt("What do I need?", null));
        assert deliver().prompt().equals("What do I need?");
        prompts.add(new Prompt("Time for a break?", null));
        Set<String> available = Set.of(first, "What do I need?", "Time for a break?");
        String last = deliver().prompt();
        assert last.equals("Time for a break?");
        for (int round = 0; round < 4; ++round) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < available.size(); i++) {
                Post post = deliver();
                assert !post.prompt().equals(last);
                assert new Reminders(files, clock, phone).open(post.id()).post().equals(post);
                last = post.prompt();
                seen.add(last);
            }
            assert seen.equals(available);
        }
    }

    private void avoidRepeatAfterEdits() {
        String original = deliver().prompt();
        prompts.edit(0, new Prompt("Look up", null));
        prompts.add(new Prompt(original, null));
        assert deliver().prompt().equals("Look up");
        assert deliver().prompt().equals(original);
    }

    private void keepPostedImage() throws IOException {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        var image = prompts.saveImage(png);
        prompts.edit(0, new Prompt("Look up", image));
        Post post = deliver();
        assert post.image().equals(image);
        prompts.edit(0, new Prompt("Changed", null));
        var opened = new Reminders(files, clock, phone).open(post.id()).post();
        assert opened.equals(post);
        assert new History(files).posts().get(0).equals(post);
        assert Arrays.equals(Files.readAllBytes(new Prompts(files).image(opened.image())), png);
        assert deliver().image() == null;
    }

    private void requirePromptText() {
        try {
            prompts.edit(0, new Prompt("   ", null));
            throw new AssertionError("Accepted an empty prompt");
        } catch (IllegalArgumentException expected) {
            assert deliver().prompt().equals("Do I still want to be doing this?");
        }
    }

    private void editStartingPrompt() {
        assert prompts.all().size() == 1;
        assert prompts.all().get(0).text().equals("Do I still want to be doing this?");
        prompts.edit(0, new Prompt("Still enjoying this?", null));
        Post first = deliver();
        assert first.prompt().equals("Still enjoying this?");
        prompts.edit(0, new Prompt("What comes next?", null));
        assert new Reminders(files, clock, phone).open(first.id()).post().equals(first);
        assert new History(files).posts().get(0).equals(first);
        assert prompts.all().size() == 1;
    }
}
