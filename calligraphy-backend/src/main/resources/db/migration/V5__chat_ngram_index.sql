-- V5: Add ngram fulltext index on chat_message.text_content for keyword search
ALTER TABLE chat_message ADD FULLTEXT INDEX ft_text_content(text_content) WITH PARSER ngram;
