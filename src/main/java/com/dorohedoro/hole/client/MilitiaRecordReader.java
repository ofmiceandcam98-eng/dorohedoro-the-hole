package com.dorohedoro.hole.client;

import com.dorohedoro.hole.militia.MilitiaRecords;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;

/** Opens a militia record in vanilla's book reader. Client only. */
public final class MilitiaRecordReader {
    private MilitiaRecordReader() {}

    public static void open(int n) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(MilitiaRecords.pages(n))));
    }
}
