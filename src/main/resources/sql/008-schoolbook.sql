CREATE INDEX IF NOT EXISTS idx_word_user_recipient_word_id ON schoolbook.word_user_recipient(word_id);
CREATE INDEX IF NOT EXISTS idx_word_user_recipient_user_id ON schoolbook.word_user_recipient(user_id);
CREATE INDEX IF NOT EXISTS idx_word_owner ON schoolbook.word(owner);
CREATE INDEX IF NOT EXISTS idx_acknowledgment_word_owner ON schoolbook.acknowledgment(word_id, owner);