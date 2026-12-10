package org.scijava.ui.config.fiji.listeners;

import java.util.function.Consumer;

import org.apposed.appose.BuildListener;
import org.apposed.appose.TaskEvent;
import org.scijava.ui.config.visitors.gui.Progress;

/**
 * Implementation of a BuildListener and a Consumer&lt;TaskEvent&gt; that writes
 * everything to a Config-UI Progress instance: task messages, build output,
 * build errors, and build progress titles.
 */
public class ProgressApposeListener implements BuildListener, Consumer< TaskEvent >
{

	private final Progress progress;

	public ProgressApposeListener( final Progress progress )
	{
		this.progress = progress;
	}

	@Override
	public void accept( final TaskEvent event )
	{
		if ( event.message != null && !event.message.isEmpty() )
			progress.message( event.responseType + " - " + event.message );
		if ( event.maximum > 0 )
			progress.set( ( double ) event.current / event.maximum );
	}

	protected void log( final String msg )
	{
		if ( msg != null && !msg.isEmpty() )
			progress.message( msg );
	}

	/**
	 * Build progress titles (e.g. "Solving") go to the panel as well; the
	 * fraction itself is too coarse to be useful in the panel.
	 */
	protected void log( final String msg, final double progress )
	{
		log( msg );
	}

	@Override
	public void buildStarted( final String envName )
	{
		log( "[" + envName + "] Build started" );
	}

	@Override
	public void buildProgress( final String envName, final String title, final long current, final long maximum )
	{
		log( "[" + envName + "] " + title, ( double ) current / maximum );
	}

	@Override
	public void buildError( final String envName, final String text )
	{
		/*
		 * NB: Pixi writes its regular chatter, including the success line, to
		 * stderr. Do not prefix it with ERROR: real build failures are reported
		 * through buildFinished and by the thrown BuildException.
		 */
		log( "[" + envName + "] " + text );
	}

	@Override
	public void buildFinished( final String envName, final Throwable error )
	{
		if ( error == null )
			log( "[" + envName + "] Build finished" );
		else
		{
			log( "[" + envName + "] Build finished with error: " + error.getMessage() );
			error.printStackTrace();
		}
	}
}
