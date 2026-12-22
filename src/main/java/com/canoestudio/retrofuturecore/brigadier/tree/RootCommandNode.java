// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT license.

package com.canoestudio.retrofuturecore.brigadier.tree;

import com.canoestudio.retrofuturecore.brigadier.StringReader;
import com.canoestudio.retrofuturecore.brigadier.builder.ArgumentBuilder;
import com.canoestudio.retrofuturecore.brigadier.context.CommandContext;
import com.canoestudio.retrofuturecore.brigadier.context.CommandContextBuilder;
import com.canoestudio.retrofuturecore.brigadier.exceptions.CommandSyntaxException;
import com.canoestudio.retrofuturecore.brigadier.suggestion.Suggestions;
import com.canoestudio.retrofuturecore.brigadier.suggestion.SuggestionsBuilder;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

public class RootCommandNode<S> extends CommandNode<S> {
    public RootCommandNode() {
        super(null, c -> true, null, s -> Collections.singleton(s.getSource()), false);
    }

    @Override
    public String getName() {
        return "";
    }

    @Override
    public String getUsageText() {
        return "";
    }

    @Override
    public void parse(final StringReader reader, final CommandContextBuilder<S> contextBuilder) throws CommandSyntaxException {
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) {
        return Suggestions.empty();
    }

    @Override
    public boolean isValidInput(final String input) {
        return false;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RootCommandNode)) return false;
        return super.equals(o);
    }

    @Override
    public ArgumentBuilder<S, ?> createBuilder() {
        throw new IllegalStateException("Cannot convert root into a builder");
    }

    @Override
    protected String getSortedKey() {
        return "";
    }

    @Override
    public Collection<String> getExamples() {
        return Collections.emptyList();
    }

    @Override
    public String toString() {
        return "<root>";
    }
}
