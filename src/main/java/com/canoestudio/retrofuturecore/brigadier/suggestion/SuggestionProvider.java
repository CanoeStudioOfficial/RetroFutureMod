// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT license.

package com.canoestudio.retrofuturecore.brigadier.suggestion;

import com.canoestudio.retrofuturecore.brigadier.context.CommandContext;
import com.canoestudio.retrofuturecore.brigadier.exceptions.CommandSyntaxException;

import java.util.concurrent.CompletableFuture;

@FunctionalInterface
public interface SuggestionProvider<S> {
    CompletableFuture<Suggestions> getSuggestions(final CommandContext<S> context, final SuggestionsBuilder builder) throws CommandSyntaxException;
}
