# An AI gives a second opinion, and decides nothing

Marking a word as Akkusativ when it is Dativ teaches a learner something wrong. Our grammar rules made no such mistake in 229 test words, but they do in lines without commas. So when a song is analysed, the backend asks a language model on Cloudflare Workers AI about the same words, without telling it our answer. Where the two differ, the admin looks closer. Learners only see what the admin confirmed.

The same model reads the lyrics of a new song and marks places that may be misheard. The admin listens and decides about each one. The AI never changes a word.

This keeps [ADR-0010](0010-no-external-calls-at-runtime.md): the call belongs to ingestion, once per song, and learners never cause one.

## Considered Options

- **The AI alone:** right for 97 % of the test words, more than the rules find. But its mistakes look as sure as its right answers, and it can't prove any of them.
- **The rules alone:** no new service. Then only the admin's eye finds the rules' mistakes among dozens of right answers.
- **A model on our own server:** no other company, but it doesn't fit into 8 GB of memory next to everything else.

## Consequences

- The song's lines go to one more company. They hold nothing about learners. The permission to use a song has to cover this.
- **Cases:** without a key, at the free limit or in an outage the song is analysed as usual, and the opinion stays empty. Analysing it again asks only about what is still open.
- **Lyrics:** without a key, songs are analysed right away. At the free limit or in an outage the song waits, and the admin repeats the check or continues without it. It comes before the translation, so a wrong line isn't translated.
- The AI can't hear the song. In our test it marked 9 of 11 wrong lines and knew the right words for 4. So there is no button that accepts all of its suggestions.
- On Workers Free the calls stop at the daily limit and cost nothing. On a paid plan they would be charged.
- The question and the model were measured together ([PROJECT_SPEC 7.10](../PROJECT_SPEC.md)). Changing either needs a new measurement.
