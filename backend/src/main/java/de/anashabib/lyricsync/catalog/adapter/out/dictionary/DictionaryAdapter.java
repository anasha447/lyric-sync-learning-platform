package de.anashabib.lyricsync.catalog.adapter.out.dictionary;

import de.anashabib.lyricsync.catalog.application.port.in.dto.EntryChoice;
import de.anashabib.lyricsync.catalog.application.port.out.DictionaryPort;
import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.SongAnalysis;
import de.anashabib.lyricsync.catalog.domain.model.Token;
import de.anashabib.lyricsync.dictionary.DictionarySearch;
import de.anashabib.lyricsync.dictionary.DictionarySearch.FoundEntry;
import de.anashabib.lyricsync.dictionary.LinkedWord;
import de.anashabib.lyricsync.dictionary.WordLinker;
import de.anashabib.lyricsync.dictionary.WordMeanings;
import de.anashabib.lyricsync.dictionary.WordToLink;
import de.anashabib.lyricsync.dictionary.WordToLink.SplitVerb;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Asks the dictionary module, and translates between its terms and the analysis's. */
@Component
@RequiredArgsConstructor
class DictionaryAdapter implements DictionaryPort {

    private static final Map<String, String> GENDERS = Map.of("Masc", "MASCULINE", "Fem", "FEMININE", "Neut", "NEUTER");
    private static final Map<String, String> MORPH_GENDERS = Map.of("MASCULINE", "Masc", "FEMININE", "Fem", "NEUTER", "Neut");

    private final WordLinker dictionary;
    private final WordMeanings meanings;
    private final DictionarySearch search;

    @Override
    public SongAnalysis link(SongAnalysis analysis) {
        Map<Integer, List<Token>> lines = new TreeMap<>(analysis.tokensByLine());
        List<WordToLink> words = new ArrayList<>();
        lines.values().forEach(tokens -> tokens.forEach(token -> words.add(toLink(token, tokens))));

        Iterator<Optional<LinkedWord>> links = dictionary.link(words).iterator();
        lines.replaceAll((index, tokens) -> linkLine(tokens, tokens.stream().map(token -> links.next()).toList()));
        return new SongAnalysis(analysis.songId(), analysis.runId(), lines);
    }

    @Override
    public Map<UUID, Entry> entries(Set<UUID> entryIds) {
        Map<UUID, Entry> entries = new HashMap<>();
        meanings.of(entryIds).forEach((id, word) -> entries.put(id, new Entry(word.partOfSpeech(), word.meanings(),
                new KeyForms(word.forms().plural(), word.forms().present(), word.forms().past(), word.forms().perfect()))));
        return entries;
    }

    @Override
    public List<EntryChoice> search(String spelling) {
        return search.find(spelling).stream().map(DictionaryAdapter::choice).toList();
    }

    @Override
    public Optional<EntryChoice> entry(UUID id, String spelling) {
        return search.entry(id, spelling).map(DictionaryAdapter::choice);
    }

    private static EntryChoice choice(FoundEntry entry) {
        return new EntryChoice(entry.id(), entry.lemma(), entry.partOfSpeech(), entry.gender(), entry.meanings());
    }

    private static List<Token> linkLine(List<Token> tokens, List<Optional<LinkedWord>> links) {
        return tokens.stream().map(token -> {
            Optional<LinkedWord> link = links.get(token.index());
            // one verb only if the dictionary has it as one: then both halves lead to the same entry
            boolean oneVerb = token.partnerIndex() != null && link.isPresent()
                    && link.equals(links.get(token.partnerIndex()));
            Token word = oneVerb ? token : token.withoutPartner();
            return link.map(found -> linked(word, found)).orElse(word);
        }).toList();
    }

    private static WordToLink toLink(Token token, List<Token> line) {
        SplitVerb split = null;
        if (token.partnerIndex() != null) {
            // in a split verb the prefix always comes second: rufe … an
            Token verb = line.get(Math.min(token.index(), token.partnerIndex()));
            Token prefix = line.get(Math.max(token.index(), token.partnerIndex()));
            split = new SplitVerb(token.separableLemma(), verb.surface(), prefix.surface());
        }
        String gender = token.morph().get("Gender");
        return new WordToLink(token.surface(), token.lemma(), token.partOfSpeech(),
                gender == null ? null : GENDERS.get(gender), token.index() == 0, split);
    }

    private static Token linked(Token token, LinkedWord link) {
        return token.linkedTo(link.entryId(), link.lemma(),
                link.gender() == null ? null : MORPH_GENDERS.get(link.gender()));
    }
}
