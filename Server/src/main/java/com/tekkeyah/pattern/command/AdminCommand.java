package com.tekkeyah.pattern.command;

/**
 * ============================================================================
 * PATTERN : COMMAND - this interface is the COMMAND
 * ----------------------------------------------------------------------------
 *   Client          : Admin (through AdminService, which builds the commands)
 *   Invoker         : AdminControlPanel, with CommandHistory for undo / redo
 *   ConcreteCommand : AddLookupCommand, UpdateLookupCommand,
 *                     DeactivateLookupCommand, ActivateLookupCommand,
 *                     DeleteLookupCommand, VerifyBeneficiaryCommand
 *   Receiver        : LookupTableService, LookupEntry, BeneficiaryProfile
 *
 * Each command is one admin action stored as an object: it keeps its receiver
 * and whatever it needs to reverse itself. A command that cannot be carried out
 * throws, and then the invoker does not record it.
 * ============================================================================
 */
public interface AdminCommand {

    void execute();

    void undo();

    String getDescription();
}
