package org.scijava.ui.config.fiji.listeners;

import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Window;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JDialog;
import javax.swing.JProgressBar;
import javax.swing.WindowConstants;

import org.scijava.ui.config.visitors.gui.Progress;

import ij.IJ;

/**
 * An implementation of {@link ProgressApposeListener} that writes messages to a
 * {@link Progress} instance and shows error messages in a IJ error dialog.
 */
public class FijiApposeProgressListener extends ProgressApposeListener
{

	private volatile JDialog progressDialog;

	private volatile JProgressBar progressBar;

	private volatile ScheduledFuture< ? > delayedShowTask;

	private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool( 1 );

	public FijiApposeProgressListener( final Progress progress )
	{
		super( progress );
	}

	@Override
	public void buildFinished( final String envName, final Throwable error )
	{
		close();
		super.buildFinished( envName, error );
	}

	public void close()
	{
		EventQueue.invokeLater( () -> {
			// Cancel the delayed show if it hasn't run yet
			if ( delayedShowTask != null )
			{
				delayedShowTask.cancel( false );
				delayedShowTask = null;
			}

			if ( progressDialog != null )
				progressDialog.dispose();
			progressDialog = null;
		} );
	}

	private final AtomicBoolean dialogHasBeenUsed = new AtomicBoolean( false );

	@Override
	protected void log( final String msg, final double progress )
	{
		dialogHasBeenUsed.set( true );
		EventQueue.invokeLater( () -> {
			if ( progressDialog == null )
			{
				// Schedule the dialog to appear after 1 second
				if ( delayedShowTask == null )
				{
					delayedShowTask = scheduler.schedule( () -> {
						EventQueue.invokeLater( () -> {
							if ( progressDialog == null && dialogHasBeenUsed.get() )
								createAndShowDialog();
						} );
					}, 100, TimeUnit.MILLISECONDS );
				}
				return; // Don't update yet, dialog not visible
			}

			// Update existing dialog
			updateProgressBar( msg, progress );
		} );
	}

	private void createAndShowDialog()
	{
		final Window owner = IJ.getInstance();
		progressDialog = new JDialog( owner, "Fiji ♥ Appose" );
		progressDialog.setDefaultCloseOperation( WindowConstants.DO_NOTHING_ON_CLOSE );
		progressBar = new JProgressBar();
		progressDialog.getContentPane().add( progressBar );
		progressBar.setFont( new Font( "Courier", Font.PLAIN, 14 ) );
		progressBar.setString( "   Installing Python environment   " );
		progressBar.setStringPainted( true );
		progressBar.setIndeterminate( true );
		progressBar.setMinimum( 0 );
		progressBar.setMaximum( 100 );
		progressDialog.pack();
		progressDialog.setLocationRelativeTo( owner );
		progressDialog.setVisible( true );
		delayedShowTask = null;
	}

	private void updateProgressBar( final String msg, final double progress )
	{
		if ( msg != null && !msg.trim().isEmpty() )
			progressBar.setString( "Building Python environment: " + msg.trim() );
		progressBar.setValue( ( int ) ( progress * 100 ) );
	}
}
