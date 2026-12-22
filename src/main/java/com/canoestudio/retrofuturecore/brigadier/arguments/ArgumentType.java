// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT license.

package com.canoestudio.retrofuturecore.brigadier.arguments;

import com.canoestudio.retrofuturecore.brigadier.StringReader;
import com.canoestudio.retrofuturecore.brigadier.context.CommandContext;
import com.canoestudio.retrofuturecore.brigadier.exceptions.CommandSyntaxException;
import com.canoestudio.retrofuturecore.brigadier.suggestion.Suggestions;
import com.canoestudio.retrofuturecore.brigadier.suggestion.SuggestionsBuilder;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

public interface ArgumentType<T> {
    T parse(StringReader reader) throws CommandSyntaxException;

    default <S> T parse(final StringReader reader, final S source) throws CommandSyntaxException {
        return parse(reader);
    }

    default <S> CompletableFuture<Suggestions> listSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) {
        return Suggestions.empty();
    }

    default Collection<String> getExamples() {
        return Collections.emptyList();
    }
}
