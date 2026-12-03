## Decisions:
- The application uses minsdk 26, because it requires java.nio.file
- OVERWRITE and LEAVE_BOTH are deferred (two tests in @Ignore), moving between partitions is not tested on the device, links are not checked when deleting, path protection is at the Recycle Bin level, FileNotFound when a file disappears during a bypass
