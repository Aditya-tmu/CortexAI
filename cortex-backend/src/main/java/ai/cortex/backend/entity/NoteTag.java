package ai.cortex.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "note_tags")
public class NoteTag {

    @EmbeddedId
    private NoteTagId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("noteId")
    @JoinColumn(name = "note_id")
    private Note note;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("tagId")
    @JoinColumn(name = "tag_id")
    private Tag tag;

    public NoteTag() {}

    public NoteTag(Note note, Tag tag) {
        this.note = note;
        this.tag = tag;
        this.id = new NoteTagId(note.getId(), tag.getId());
    }

    public NoteTagId getId() { return id; }
    public void setId(NoteTagId id) { this.id = id; }

    public Note getNote() { return note; }
    public void setNote(Note note) { this.note = note; }

    public Tag getTag() { return tag; }
    public void setTag(Tag tag) { this.tag = tag; }
}
